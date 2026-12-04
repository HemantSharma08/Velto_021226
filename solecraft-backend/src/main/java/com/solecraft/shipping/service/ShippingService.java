package com.solecraft.shipping.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.common.dto.PagedResponse;
import com.solecraft.common.util.SecurityUtils;
import com.solecraft.event.OrderDeliveredEvent;
import com.solecraft.event.OrderShippedEvent;
import com.solecraft.exception.BadRequestException;
import com.solecraft.exception.DuplicateResourceException;
import com.solecraft.exception.InvalidOrderStatusException;
import com.solecraft.exception.ResourceNotFoundException;
import com.solecraft.order.entity.Order;
import com.solecraft.order.entity.OrderStatus;
import com.solecraft.order.entity.OrderStatusHistory;
import com.solecraft.order.mapper.OrderMapper;
import com.solecraft.order.repository.OrderRepository;
import com.solecraft.payment.entity.PaymentMethod;
import com.solecraft.payment.entity.PaymentStatus;
import com.solecraft.shipping.dto.CreateShipmentRequest;
import com.solecraft.shipping.dto.OrderTrackingResponse;
import com.solecraft.shipping.dto.ShipmentResponse;
import com.solecraft.shipping.dto.UpdateShipmentRequest;
import com.solecraft.shipping.entity.Shipment;
import com.solecraft.shipping.entity.ShippingStatus;
import com.solecraft.shipping.mapper.ShipmentMapper;
import com.solecraft.shipping.repository.ShipmentRepository;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ShippingService {

    private static final Set<String> ALLOWED_SORTS = Set.of(
            "id", "shippingStatus", "estimatedDeliveryDate", "shippedAt", "deliveredAt", "createdAt"
    );

    private final ShipmentRepository shipmentRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ShipmentMapper shipmentMapper;
    private final OrderMapper orderMapper;
    private final ApplicationEventPublisher eventPublisher;

    public ShipmentResponse createShipment(CreateShipmentRequest request) {
        Order order = orderRepository.findDetailedById(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + request.getOrderId()));

        if (shipmentRepository.existsByOrderId(order.getId())) {
            throw new DuplicateResourceException("Shipment already exists for order " + order.getOrderNumber());
        }

        if (order.getOrderStatus() != OrderStatus.CONFIRMED
                && order.getOrderStatus() != OrderStatus.PROCESSING
                && order.getOrderStatus() != OrderStatus.PACKED) {
            throw new InvalidOrderStatusException(
                    "Shipment can only be created for CONFIRMED, PROCESSING, or PACKED orders. Current: "
                            + order.getOrderStatus()
            );
        }

        String trackingId = request.getTrackingId() != null && !request.getTrackingId().isBlank()
                ? request.getTrackingId().trim().toUpperCase()
                : generateTrackingId();

        if (shipmentRepository.findByTrackingId(trackingId).isPresent()) {
            throw new DuplicateResourceException("Tracking ID already exists: " + trackingId);
        }

        Shipment shipment = new Shipment();
        shipment.setOrder(order);
        shipment.setShippingProvider(request.getShippingProvider().trim());
        shipment.setTrackingId(trackingId);
        shipment.setShippingStatus(ShippingStatus.LABEL_CREATED);
        shipment.setEstimatedDeliveryDate(
                request.getEstimatedDeliveryDate() != null
                        ? request.getEstimatedDeliveryDate()
                        : LocalDate.now().plusDays(5)
        );
        shipment.setCurrentLocation(
                request.getCurrentLocation() != null && !request.getCurrentLocation().isBlank()
                        ? request.getCurrentLocation().trim()
                        : "Solecraft Central Fulfillment Hub"
        );
        shipment.setRemarks(request.getRemarks() != null ? request.getRemarks().trim() : "Shipping label generated.");

        return shipmentMapper.toResponse(shipmentRepository.save(shipment));
    }

    public ShipmentResponse updateShipment(Long shipmentId, UpdateShipmentRequest request) {
        String actorEmail = SecurityUtils.getCurrentUserEmail();
        Shipment shipment = shipmentRepository.findDetailedById(shipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with id: " + shipmentId));

        if (request.getTrackingId() != null && !request.getTrackingId().isBlank()) {
            String trackingId = request.getTrackingId().trim().toUpperCase();
            if (shipmentRepository.existsByTrackingIdAndIdNot(trackingId, shipmentId)) {
                throw new DuplicateResourceException("Tracking ID already exists: " + trackingId);
            }
            shipment.setTrackingId(trackingId);
        }
        if (request.getShippingProvider() != null && !request.getShippingProvider().isBlank()) {
            shipment.setShippingProvider(request.getShippingProvider().trim());
        }
        if (request.getEstimatedDeliveryDate() != null) {
            shipment.setEstimatedDeliveryDate(request.getEstimatedDeliveryDate());
        }
        if (request.getCurrentLocation() != null && !request.getCurrentLocation().isBlank()) {
            shipment.setCurrentLocation(request.getCurrentLocation().trim());
        }
        if (request.getRemarks() != null && !request.getRemarks().isBlank()) {
            shipment.setRemarks(request.getRemarks().trim());
        }

        ShippingStatus newShipStatus = request.getShippingStatus();
        shipment.setShippingStatus(newShipStatus);

        Order order = shipment.getOrder();
        syncOrderWithShipment(shipment, order, newShipStatus, actorEmail);

        orderRepository.save(order);
        return shipmentMapper.toResponse(shipmentRepository.save(shipment));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ShipmentResponse> getAllShipments(ShippingStatus status, Pageable pageable) {
        Pageable safePageable = sanitizePageable(pageable);
        Page<Shipment> page = status != null
                ? shipmentRepository.findByShippingStatus(status, safePageable)
                : shipmentRepository.findAll(safePageable);
        return PagedResponse.from(page.map(shipmentMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public ShipmentResponse getShipmentById(Long shipmentId) {
        Shipment shipment = shipmentRepository.findDetailedById(shipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with id: " + shipmentId));
        return shipmentMapper.toResponse(shipment);
    }

    @Transactional(readOnly = true)
    public OrderTrackingResponse trackMyOrder(Long orderId) {
        String email = SecurityUtils.getCurrentUserEmail();
        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + email));

        Order order = orderRepository.findDetailedById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));

        if (!order.getUser().getId().equals(customer.getId())) {
            throw new AccessDeniedException("You do not have permission to track another customer's order.");
        }

        OrderTrackingResponse response = new OrderTrackingResponse();
        response.setOrderId(order.getId());
        response.setOrderNumber(order.getOrderNumber());
        response.setOrderStatus(order.getOrderStatus());
        response.setShippingAddress(orderMapper.toAddressResponse(order.getShippingAddress()));
        response.setStatusHistory(order.getStatusHistory().stream()
                .map(orderMapper::toHistoryResponse)
                .toList());

        shipmentRepository.findByOrderId(orderId).ifPresentOrElse(
                s -> {
                    response.setShipmentCreated(true);
                    response.setShipment(shipmentMapper.toResponse(s));
                },
                () -> response.setShipmentCreated(false)
        );

        return response;
    }

    private void syncOrderWithShipment(
            Shipment shipment,
            Order order,
            ShippingStatus shipStatus,
            String actorEmail) {

        if (order.getOrderStatus() == OrderStatus.CANCELLED || order.getOrderStatus() == OrderStatus.RETURNED) {
            throw new BadRequestException("Cannot update shipment for a " + order.getOrderStatus() + " order.");
        }

        if ((shipStatus == ShippingStatus.PICKED_UP || shipStatus == ShippingStatus.IN_TRANSIT)
                && (order.getOrderStatus() == OrderStatus.CONFIRMED
                        || order.getOrderStatus() == OrderStatus.PROCESSING
                        || order.getOrderStatus() == OrderStatus.PACKED)) {

            if (shipment.getShippedAt() == null) {
                shipment.setShippedAt(LocalDateTime.now());
            }
            OrderStatus prev = order.getOrderStatus();
            order.setOrderStatus(OrderStatus.SHIPPED);
            addHistory(order, prev, OrderStatus.SHIPPED,
                    "Shipment " + shipment.getTrackingId() + " dispatched (" + shipStatus + ").", actorEmail);

            eventPublisher.publishEvent(new OrderShippedEvent(
                    order.getId(),
                    order.getOrderNumber(),
                    shipment.getTrackingId(),
                    shipment.getShippingProvider(),
                    order.getUser().getEmail()
            ));
        } else if (shipStatus == ShippingStatus.OUT_FOR_DELIVERY
                && order.getOrderStatus() == OrderStatus.SHIPPED) {

            order.setOrderStatus(OrderStatus.OUT_FOR_DELIVERY);
            addHistory(order, OrderStatus.SHIPPED, OrderStatus.OUT_FOR_DELIVERY,
                    "Shipment " + shipment.getTrackingId() + " is out for delivery.", actorEmail);
        } else if (shipStatus == ShippingStatus.DELIVERED
                && (order.getOrderStatus() == OrderStatus.OUT_FOR_DELIVERY
                        || order.getOrderStatus() == OrderStatus.SHIPPED)) {

            if (shipment.getShippedAt() == null) {
                shipment.setShippedAt(LocalDateTime.now());
            }
            if (shipment.getDeliveredAt() == null) {
                shipment.setDeliveredAt(LocalDateTime.now());
            }
            OrderStatus prev = order.getOrderStatus();
            order.setOrderStatus(OrderStatus.DELIVERED);
            if (order.getPaymentMethod() == PaymentMethod.COD
                    && order.getPaymentStatus() == PaymentStatus.PENDING) {
                order.setPaymentStatus(PaymentStatus.SUCCESS);
            }
            addHistory(order, prev, OrderStatus.DELIVERED,
                    "Shipment " + shipment.getTrackingId() + " delivered.", actorEmail);

            eventPublisher.publishEvent(new OrderDeliveredEvent(
                    order.getId(),
                    order.getOrderNumber(),
                    shipment.getTrackingId(),
                    order.getUser().getEmail()
            ));
        }
    }

    private void addHistory(
            Order order,
            OrderStatus previous,
            OrderStatus next,
            String remarks,
            String actorEmail) {

        OrderStatusHistory history = new OrderStatusHistory();
        history.setPreviousStatus(previous);
        history.setNewStatus(next);
        history.setRemarks(remarks);
        history.setChangedByEmail(actorEmail);
        order.addStatusHistory(history);
    }

    private String generateTrackingId() {
        return "SC-TRK-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }

    private Pageable sanitizePageable(Pageable pageable) {
        if (pageable == null) {
            return PageRequest.of(0, 12, Sort.by(Sort.Direction.DESC, "createdAt"));
        }
        int page = Math.max(0, pageable.getPageNumber());
        int size = pageable.getPageSize() <= 0 ? 12 : Math.min(pageable.getPageSize(), 100);
        var safeOrders = pageable.getSort().stream()
                .filter(o -> ALLOWED_SORTS.contains(o.getProperty()))
                .toList();
        Sort sort = safeOrders.isEmpty()
                ? Sort.by(Sort.Direction.DESC, "createdAt")
                : Sort.by(safeOrders);
        return PageRequest.of(page, size, sort);
    }
}
