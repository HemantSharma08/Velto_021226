package com.solecraft.order.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.address.dto.AddressRequest;
import com.solecraft.address.entity.Address;
import com.solecraft.address.entity.AddressType;
import com.solecraft.address.service.AddressService;
import com.solecraft.cart.entity.Cart;
import com.solecraft.cart.entity.CartItem;
import com.solecraft.cart.repository.CartRepository;
import com.solecraft.common.dto.PagedResponse;
import com.solecraft.common.util.SecurityUtils;
import com.solecraft.event.OrderCancelledEvent;
import com.solecraft.event.OrderPlacedEvent;
import com.solecraft.event.OrderStatusChangedEvent;
import com.solecraft.exception.BadRequestException;
import com.solecraft.exception.InvalidOrderStatusException;
import com.solecraft.exception.ResourceNotFoundException;
import com.solecraft.inventory.service.InventoryService;
import com.solecraft.order.dto.CheckoutRequest;
import com.solecraft.order.dto.OrderResponse;
import com.solecraft.order.dto.OrderSummaryResponse;
import com.solecraft.order.dto.UpdateOrderStatusRequest;
import com.solecraft.order.entity.Order;
import com.solecraft.order.entity.OrderAddress;
import com.solecraft.order.entity.OrderItem;
import com.solecraft.order.entity.OrderStatus;
import com.solecraft.order.entity.OrderStatusHistory;
import com.solecraft.order.mapper.OrderMapper;
import com.solecraft.order.repository.OrderRepository;
import com.solecraft.order.repository.OrderSpecification;
import com.solecraft.payment.entity.PaymentMethod;
import com.solecraft.payment.entity.PaymentStatus;
import com.solecraft.product.entity.Product;
import com.solecraft.product.entity.ProductImage;
import com.solecraft.product.entity.ProductVariant;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderService {

    private static final Set<String> ALLOWED_ORDER_SORTS = Set.of(
            "id", "orderNumber", "totalAmount", "orderStatus", "paymentStatus", "createdAt", "updatedAt"
    );

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final UserRepository userRepository;
    private final AddressService addressService;
    private final InventoryService inventoryService;
    private final OrderMapper orderMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.order.free-shipping-threshold:2999.00}")
    private BigDecimal freeShippingThreshold;

    @Value("${app.order.shipping-fee:149.00}")
    private BigDecimal standardShippingFee;

    @Value("${app.order.tax-rate:0.00}")
    private BigDecimal taxRate;

    public OrderResponse checkout(CheckoutRequest request) {
        User customer = getAuthenticatedUser();

        // Idempotency guard to prevent duplicate order placement
        String idempotencyKey = request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank()
                ? request.getIdempotencyKey().trim()
                : null;
        if (idempotencyKey != null) {
            var existingOrder = orderRepository.findByUserIdAndIdempotencyKey(customer.getId(), idempotencyKey);
            if (existingOrder.isPresent()) {
                return orderMapper.toResponse(existingOrder.get());
            }
        }

        Cart cart = cartRepository.findByUserId(customer.getId())
                .orElseThrow(() -> new BadRequestException("Your cart is empty. Add items before checking out."));

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new BadRequestException("Your cart is empty. Add items before checking out.");
        }

        OrderAddress shippingSnapshot = resolveShippingAddress(request, customer.getId());
        OrderAddress billingSnapshot = resolveBillingAddress(request, customer.getId(), shippingSnapshot);

        String orderNumber = generateOrderNumber();

        Order order = new Order();
        order.setOrderNumber(orderNumber);
        order.setIdempotencyKey(idempotencyKey);
        order.setUser(customer);
        order.setPaymentMethod(request.getPaymentMethod());
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setNotes(request.getNotes() != null ? request.getNotes().trim() : null);
        order.setShippingAddress(shippingSnapshot);
        order.setBillingAddress(billingSnapshot);

        OrderStatus initialStatus = request.getPaymentMethod() == PaymentMethod.COD
                ? OrderStatus.CONFIRMED
                : OrderStatus.PENDING;
        order.setOrderStatus(initialStatus);

        BigDecimal subtotal = BigDecimal.ZERO;

        for (CartItem cartItem : cart.getItems()) {
            ProductVariant variant = cartItem.getProductVariant();
            int qty = cartItem.getQuantity();

            // Pessimistic lock & stock reservation
            inventoryService.reserveStockForOrder(variant.getId(), qty, orderNumber, customer);

            Product product = variant.getProduct();
            BigDecimal unitPrice = variant.getEffectivePrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(qty));

            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(product.getId());
            orderItem.setVariantId(variant.getId());
            orderItem.setProductName(product.getName());
            orderItem.setSku(variant.getSku());
            orderItem.setSize(variant.getSize());
            orderItem.setColor(variant.getColor());
            orderItem.setImageUrl(resolvePrimaryImageUrl(product.getImages()));
            orderItem.setUnitPrice(unitPrice);
            orderItem.setQuantity(qty);
            orderItem.setLineTotal(lineTotal);

            order.addItem(orderItem);
            subtotal = subtotal.add(lineTotal);
        }

        BigDecimal shippingCharge = subtotal.compareTo(freeShippingThreshold) < 0
                ? standardShippingFee
                : BigDecimal.ZERO;
        BigDecimal tax = subtotal.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = BigDecimal.ZERO;
        BigDecimal totalAmount = subtotal.subtract(discount).add(shippingCharge).add(tax);

        order.setSubtotal(subtotal);
        order.setDiscount(discount);
        order.setShippingCharge(shippingCharge);
        order.setTax(tax);
        order.setTotalAmount(totalAmount);

        OrderStatusHistory history = new OrderStatusHistory();
        history.setPreviousStatus(null);
        history.setNewStatus(initialStatus);
        history.setRemarks(request.getPaymentMethod() == PaymentMethod.COD
                ? "Order placed and confirmed with Cash on Delivery."
                : "Order placed; awaiting online payment confirmation.");
        history.setChangedByEmail(customer.getEmail());
        order.addStatusHistory(history);

        Order savedOrder = orderRepository.save(order);

        // Clear customer cart after successful order placement
        cart.getItems().clear();
        cartRepository.save(cart);

        eventPublisher.publishEvent(new OrderPlacedEvent(
                savedOrder.getId(),
                savedOrder.getOrderNumber(),
                customer.getEmail(),
                savedOrder.getTotalAmount(),
                savedOrder.getPaymentMethod()
        ));

        return orderMapper.toResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderSummaryResponse> getMyOrders(Pageable pageable) {
        User customer = getAuthenticatedUser();
        Page<Order> page = orderRepository.findByUserId(
                customer.getId(),
                sanitizePageable(pageable)
        );
        return PagedResponse.from(page.map(orderMapper::toSummaryResponse));
    }

    @Transactional(readOnly = true)
    public OrderResponse getMyOrderById(Long orderId) {
        User customer = getAuthenticatedUser();
        Order order = getOwnedOrder(orderId, customer.getId());
        return orderMapper.toResponse(order);
    }

    public OrderResponse cancelMyOrder(Long orderId, String reason) {
        User customer = getAuthenticatedUser();
        Order order = getOwnedOrder(orderId, customer.getId());

        if (!order.getOrderStatus().isCancellableByCustomer()) {
            throw new InvalidOrderStatusException(
                    "Order in status '" + order.getOrderStatus() + "' cannot be cancelled."
            );
        }

        OrderStatus previousStatus = order.getOrderStatus();
        restoreOrderStock(order, customer, "Order cancelled by customer: " + reason.trim());

        if (order.getPaymentStatus() == PaymentStatus.SUCCESS) {
            order.setPaymentStatus(PaymentStatus.REFUNDED);
        }
        order.setOrderStatus(OrderStatus.CANCELLED);

        recordStatusChange(order, previousStatus, OrderStatus.CANCELLED, reason.trim(), customer.getEmail());
        Order saved = orderRepository.save(order);

        eventPublisher.publishEvent(new OrderCancelledEvent(
                saved.getId(), saved.getOrderNumber(), customer.getEmail(), reason.trim()
        ));

        return orderMapper.toResponse(saved);
    }

    public OrderResponse requestReturn(Long orderId, String reason) {
        User customer = getAuthenticatedUser();
        Order order = getOwnedOrder(orderId, customer.getId());

        if (order.getOrderStatus() != OrderStatus.DELIVERED) {
            throw new InvalidOrderStatusException(
                    "Return can only be requested for DELIVERED orders. Current status: " + order.getOrderStatus()
            );
        }

        order.setOrderStatus(OrderStatus.RETURN_REQUESTED);
        recordStatusChange(order, OrderStatus.DELIVERED, OrderStatus.RETURN_REQUESTED,
                reason.trim(), customer.getEmail());

        Order saved = orderRepository.save(order);
        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                saved.getId(), saved.getOrderNumber(), customer.getEmail(),
                OrderStatus.DELIVERED, OrderStatus.RETURN_REQUESTED
        ));
        return orderMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderSummaryResponse> searchOrders(
            String keyword,
            OrderStatus status,
            PaymentStatus paymentStatus,
            Pageable pageable) {

        Page<Order> page = orderRepository.findAll(
                OrderSpecification.withFilters(keyword, status, paymentStatus, null),
                sanitizePageable(pageable)
        );
        return PagedResponse.from(page.map(orderMapper::toSummaryResponse));
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId) {
        Order order = orderRepository.findDetailedById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        return orderMapper.toResponse(order);
    }

    public OrderResponse updateOrderStatus(Long orderId, UpdateOrderStatusRequest request) {
        User actor = getAuthenticatedUser();
        Order order = orderRepository.findDetailedById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));

        OrderStatus currentStatus = order.getOrderStatus();
        OrderStatus targetStatus = request.getStatus();

        if (!currentStatus.canTransitionTo(targetStatus)) {
            throw new InvalidOrderStatusException(
                    "Invalid order status transition from " + currentStatus + " to " + targetStatus + "."
            );
        }

        String remarks = request.getRemarks() != null && !request.getRemarks().isBlank()
                ? request.getRemarks().trim()
                : "Order status updated to " + targetStatus;

        if (targetStatus.requiresStockRestoration()) {
            restoreOrderStock(order, actor, remarks);
            if (order.getPaymentStatus() == PaymentStatus.SUCCESS) {
                order.setPaymentStatus(PaymentStatus.REFUNDED);
            }
        }

        if (targetStatus == OrderStatus.DELIVERED
                && order.getPaymentMethod() == PaymentMethod.COD
                && order.getPaymentStatus() == PaymentStatus.PENDING) {
            order.setPaymentStatus(PaymentStatus.SUCCESS);
        }

        order.setOrderStatus(targetStatus);
        recordStatusChange(order, currentStatus, targetStatus, remarks, actor.getEmail());

        Order saved = orderRepository.save(order);

        if (targetStatus == OrderStatus.CANCELLED) {
            eventPublisher.publishEvent(new OrderCancelledEvent(
                    saved.getId(), saved.getOrderNumber(), order.getUser().getEmail(), remarks
            ));
        } else {
            eventPublisher.publishEvent(new OrderStatusChangedEvent(
                    saved.getId(), saved.getOrderNumber(), order.getUser().getEmail(), currentStatus, targetStatus
            ));
        }

        return orderMapper.toResponse(saved);
    }

    // --- Helpers ---

    private void restoreOrderStock(Order order, User actor, String reason) {
        for (OrderItem item : order.getItems()) {
            inventoryService.restoreStockForOrder(
                    item.getVariantId(),
                    item.getQuantity(),
                    order.getOrderNumber(),
                    actor,
                    reason
            );
        }
    }

    private void recordStatusChange(
            Order order,
            OrderStatus previousStatus,
            OrderStatus newStatus,
            String remarks,
            String actorEmail) {

        OrderStatusHistory history = new OrderStatusHistory();
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setRemarks(remarks);
        history.setChangedByEmail(actorEmail);
        order.addStatusHistory(history);
    }

    private Order getOwnedOrder(Long orderId, Long userId) {
        Order order = orderRepository.findDetailedById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        if (!order.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You do not have permission to access another customer's order.");
        }
        return order;
    }

    private OrderAddress resolveShippingAddress(CheckoutRequest request, Long userId) {
        if (request.getShippingAddressId() != null) {
            Address saved = addressService.getOwnedAddressEntity(request.getShippingAddressId(), userId);
            return snapshotFromEntity(saved);
        }
        if (request.getShippingAddress() != null) {
            return snapshotFromRequest(request.getShippingAddress());
        }
        throw new BadRequestException("Either shippingAddressId or shippingAddress must be provided.");
    }

    private OrderAddress resolveBillingAddress(
            CheckoutRequest request,
            Long userId,
            OrderAddress shippingSnapshot) {

        if (request.getBillingAddressId() != null) {
            Address saved = addressService.getOwnedAddressEntity(request.getBillingAddressId(), userId);
            return snapshotFromEntity(saved);
        }
        if (request.getBillingAddress() != null) {
            return snapshotFromRequest(request.getBillingAddress());
        }
        OrderAddress copy = new OrderAddress();
        copy.setFullName(shippingSnapshot.getFullName());
        copy.setPhone(shippingSnapshot.getPhone());
        copy.setAddressLine1(shippingSnapshot.getAddressLine1());
        copy.setAddressLine2(shippingSnapshot.getAddressLine2());
        copy.setCity(shippingSnapshot.getCity());
        copy.setState(shippingSnapshot.getState());
        copy.setPostalCode(shippingSnapshot.getPostalCode());
        copy.setCountry(shippingSnapshot.getCountry());
        copy.setAddressType(shippingSnapshot.getAddressType());
        return copy;
    }

    private OrderAddress snapshotFromEntity(Address addr) {
        OrderAddress snapshot = new OrderAddress();
        snapshot.setFullName(addr.getFullName());
        snapshot.setPhone(addr.getPhone());
        snapshot.setAddressLine1(addr.getAddressLine1());
        snapshot.setAddressLine2(addr.getAddressLine2());
        snapshot.setCity(addr.getCity());
        snapshot.setState(addr.getState());
        snapshot.setPostalCode(addr.getPostalCode());
        snapshot.setCountry(addr.getCountry());
        snapshot.setAddressType(addr.getAddressType());
        return snapshot;
    }

    private OrderAddress snapshotFromRequest(AddressRequest req) {
        OrderAddress snapshot = new OrderAddress();
        snapshot.setFullName(req.getFullName().trim());
        snapshot.setPhone(req.getPhone().trim());
        snapshot.setAddressLine1(req.getAddressLine1().trim());
        snapshot.setAddressLine2(req.getAddressLine2() != null ? req.getAddressLine2().trim() : null);
        snapshot.setCity(req.getCity().trim());
        snapshot.setState(req.getState().trim());
        snapshot.setPostalCode(req.getPostalCode().trim());
        snapshot.setCountry(req.getCountry().trim());
        snapshot.setAddressType(req.getAddressType() != null ? req.getAddressType() : AddressType.HOME);
        return snapshot;
    }

    private String resolvePrimaryImageUrl(List<ProductImage> images) {
        if (images == null || images.isEmpty()) {
            return null;
        }
        return images.stream()
                .filter(ProductImage::isPrimaryImage)
                .map(ProductImage::getImageUrl)
                .findFirst()
                .orElse(images.get(0).getImageUrl());
    }

    private String generateOrderNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String randomPart = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "SC-" + datePart + "-" + randomPart;
    }

    private User getAuthenticatedUser() {
        String email = SecurityUtils.getCurrentUserEmail();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found: " + email));
    }

    private Pageable sanitizePageable(Pageable pageable) {
        if (pageable == null) {
            return PageRequest.of(0, 12, Sort.by(Sort.Direction.DESC, "createdAt"));
        }
        int page = Math.max(0, pageable.getPageNumber());
        int size = pageable.getPageSize() <= 0 ? 12 : Math.min(pageable.getPageSize(), 100);
        var safeOrders = pageable.getSort().stream()
                .filter(o -> ALLOWED_ORDER_SORTS.contains(o.getProperty()))
                .toList();
        Sort sort = safeOrders.isEmpty()
                ? Sort.by(Sort.Direction.DESC, "createdAt")
                : Sort.by(safeOrders);
        return PageRequest.of(page, size, sort);
    }
}
