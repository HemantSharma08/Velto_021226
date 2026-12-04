package com.solecraft.payment.service;

import java.time.LocalDateTime;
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

import com.solecraft.common.dto.PagedResponse;
import com.solecraft.common.util.SecurityUtils;
import com.solecraft.event.PaymentFailedEvent;
import com.solecraft.event.PaymentSuccessfulEvent;
import com.solecraft.exception.BadRequestException;
import com.solecraft.exception.PaymentException;
import com.solecraft.exception.ResourceNotFoundException;
import com.solecraft.order.entity.Order;
import com.solecraft.order.entity.OrderStatus;
import com.solecraft.order.entity.OrderStatusHistory;
import com.solecraft.order.repository.OrderRepository;
import com.solecraft.payment.dto.InitiatePaymentRequest;
import com.solecraft.payment.dto.PaymentResponse;
import com.solecraft.payment.dto.RefundPaymentRequest;
import com.solecraft.payment.dto.VerifyPaymentRequest;
import com.solecraft.payment.entity.Payment;
import com.solecraft.payment.entity.PaymentMethod;
import com.solecraft.payment.entity.PaymentStatus;
import com.solecraft.payment.mapper.PaymentMapper;
import com.solecraft.payment.provider.PaymentGatewayOrder;
import com.solecraft.payment.provider.PaymentProvider;
import com.solecraft.payment.repository.PaymentRepository;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class PaymentService {

    private static final Set<String> ALLOWED_SORTS = Set.of("id", "amount", "paymentStatus", "createdAt", "paidAt");

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final PaymentProvider paymentProvider;
    private final PaymentMapper paymentMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.payment.currency:INR}")
    private String currency;

    public PaymentResponse initiatePayment(InitiatePaymentRequest request) {
        User customer = getAuthenticatedUser();
        Order order = orderRepository.findDetailedById(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + request.getOrderId()));

        if (!order.getUser().getId().equals(customer.getId())) {
            throw new AccessDeniedException("You do not have permission to pay for another customer's order.");
        }

        if (order.getOrderStatus() == OrderStatus.CANCELLED || order.getOrderStatus() == OrderStatus.RETURNED) {
            throw new PaymentException("Cannot initiate payment for a " + order.getOrderStatus() + " order.");
        }

        if (order.getPaymentStatus() == PaymentStatus.SUCCESS) {
            throw new PaymentException("Order " + order.getOrderNumber() + " is already paid.");
        }

        PaymentMethod method = request.getPaymentMethod() != null
                ? request.getPaymentMethod()
                : order.getPaymentMethod();

        // Always compute payment amount from backend Order entity
        Payment payment = new Payment();
        payment.setPaymentNumber(generatePaymentNumber());
        payment.setOrder(order);
        payment.setUser(customer);
        payment.setPaymentMethod(method);
        payment.setPaymentStatus(PaymentStatus.PENDING);
        payment.setAmount(order.getTotalAmount());
        payment.setCurrency(currency);

        if (method == PaymentMethod.COD) {
            payment.setProviderName("COD");
            order.setPaymentMethod(PaymentMethod.COD);
            if (order.getOrderStatus() == OrderStatus.PENDING) {
                transitionOrderToConfirmed(order, "Switched to Cash on Delivery.", customer.getEmail());
            }
            orderRepository.save(order);
        } else {
            PaymentGatewayOrder gatewayOrder = paymentProvider.createGatewayOrder(order, payment);
            payment.setProviderName(gatewayOrder.getProviderName());
            payment.setGatewayOrderId(gatewayOrder.getGatewayOrderId());
            order.setPaymentMethod(PaymentMethod.ONLINE);
            orderRepository.save(order);
        }

        Payment saved = paymentRepository.save(payment);
        return paymentMapper.toResponse(saved);
    }

    @Transactional(noRollbackFor = PaymentException.class)
    public PaymentResponse verifyPayment(VerifyPaymentRequest request) {
        User customer = getAuthenticatedUser();
        Payment payment = paymentRepository.findDetailedById(request.getPaymentId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + request.getPaymentId()));

        if (!payment.getUser().getId().equals(customer.getId())) {
            throw new AccessDeniedException("You do not have permission to verify another customer's payment.");
        }

        if (payment.getPaymentMethod() != PaymentMethod.ONLINE) {
            throw new PaymentException("Only ONLINE payments require gateway verification.");
        }

        if (payment.getPaymentStatus() == PaymentStatus.SUCCESS) {
            throw new PaymentException("Payment " + payment.getPaymentNumber() + " is already verified.");
        }

        Order order = payment.getOrder();

        if (Boolean.TRUE.equals(request.getSimulateFailure())) {
            if (!paymentProvider.isSimulatedMode()) {
                throw new BadRequestException("Failure simulation is only permitted in local mock mode.");
            }
            return handleFailedVerification(payment, order, "Simulated payment failure requested.", customer.getEmail());
        }

        boolean signatureValid = paymentProvider.verifySignature(
                payment.getGatewayOrderId(),
                request.getGatewayPaymentId().trim(),
                request.getGatewaySignature()
        );

        if (!signatureValid) {
            return handleFailedVerification(payment, order, "Invalid payment gateway signature.", customer.getEmail());
        }

        payment.setGatewayPaymentId(request.getGatewayPaymentId().trim());
        payment.setGatewaySignature(request.getGatewaySignature().trim());
        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        payment.setFailureReason(null);
        payment.setPaidAt(LocalDateTime.now());

        order.setPaymentStatus(PaymentStatus.SUCCESS);
        if (order.getOrderStatus() == OrderStatus.PENDING) {
            transitionOrderToConfirmed(order, "Online payment verified (" + payment.getPaymentNumber() + ").",
                    customer.getEmail());
        }

        orderRepository.save(order);
        Payment saved = paymentRepository.save(payment);

        eventPublisher.publishEvent(new PaymentSuccessfulEvent(
                saved.getId(),
                saved.getPaymentNumber(),
                order.getOrderNumber(),
                customer.getEmail(),
                saved.getAmount()
        ));

        return paymentMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getMyPaymentById(Long paymentId) {
        User customer = getAuthenticatedUser();
        Payment payment = paymentRepository.findDetailedById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + paymentId));

        if (!payment.getUser().getId().equals(customer.getId())) {
            throw new AccessDeniedException("You do not have permission to view another customer's payment.");
        }
        return paymentMapper.toResponse(payment);
    }

    @Transactional(readOnly = true)
    public PagedResponse<PaymentResponse> getMyPayments(Pageable pageable) {
        User customer = getAuthenticatedUser();
        Page<Payment> page = paymentRepository.findByUserId(customer.getId(), sanitizePageable(pageable));
        return PagedResponse.from(page.map(paymentMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getMyOrderPayments(Long orderId) {
        User customer = getAuthenticatedUser();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        if (!order.getUser().getId().equals(customer.getId())) {
            throw new AccessDeniedException("You do not have permission to view another customer's order payments.");
        }
        return paymentRepository.findByOrderIdOrderByCreatedAtDesc(orderId)
                .stream()
                .map(paymentMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<PaymentResponse> getAllPayments(PaymentStatus status, Pageable pageable) {
        Pageable safePageable = sanitizePageable(pageable);
        Page<Payment> page = status != null
                ? paymentRepository.findByPaymentStatus(status, safePageable)
                : paymentRepository.findAll(safePageable);
        return PagedResponse.from(page.map(paymentMapper::toResponse));
    }

    public PaymentResponse refundPayment(Long paymentId, RefundPaymentRequest request) {
        Payment payment = paymentRepository.findDetailedById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + paymentId));

        if (payment.getPaymentStatus() != PaymentStatus.SUCCESS) {
            throw new PaymentException("Only successful payments can be refunded.");
        }

        Order order = payment.getOrder();
        if (order.getOrderStatus() != OrderStatus.CANCELLED && order.getOrderStatus() != OrderStatus.RETURNED) {
            throw new PaymentException("Refund requires order to be CANCELLED or RETURNED first.");
        }

        String ref = request.getRefundReference() != null && !request.getRefundReference().isBlank()
                ? request.getRefundReference().trim()
                : "REF-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();

        payment.setPaymentStatus(PaymentStatus.REFUNDED);
        payment.setRefundedAmount(payment.getAmount());
        payment.setRefundReference(ref);
        payment.setRefundedAt(LocalDateTime.now());
        payment.setFailureReason(request.getReason().trim());

        order.setPaymentStatus(PaymentStatus.REFUNDED);
        orderRepository.save(order);

        return paymentMapper.toResponse(paymentRepository.save(payment));
    }

    private PaymentResponse handleFailedVerification(
            Payment payment,
            Order order,
            String reason,
            String customerEmail) {

        payment.setPaymentStatus(PaymentStatus.FAILED);
        payment.setFailureReason(reason);
        order.setPaymentStatus(PaymentStatus.FAILED);

        orderRepository.save(order);
        Payment saved = paymentRepository.save(payment);

        eventPublisher.publishEvent(new PaymentFailedEvent(
                saved.getId(),
                saved.getPaymentNumber(),
                order.getOrderNumber(),
                customerEmail,
                reason
        ));

        throw new PaymentException(reason);
    }

    private void transitionOrderToConfirmed(Order order, String remarks, String actorEmail) {
        OrderStatus prev = order.getOrderStatus();
        order.setOrderStatus(OrderStatus.CONFIRMED);
        OrderStatusHistory history = new OrderStatusHistory();
        history.setPreviousStatus(prev);
        history.setNewStatus(OrderStatus.CONFIRMED);
        history.setRemarks(remarks);
        history.setChangedByEmail(actorEmail);
        order.addStatusHistory(history);
    }

    private User getAuthenticatedUser() {
        String email = SecurityUtils.getCurrentUserEmail();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found: " + email));
    }

    private String generatePaymentNumber() {
        return "PAY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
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
