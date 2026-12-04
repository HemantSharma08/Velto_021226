package com.solecraft.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.solecraft.order.entity.OrderStatus;
import com.solecraft.payment.entity.PaymentMethod;
import com.solecraft.payment.entity.PaymentStatus;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class OrderResponse {

    private Long id;
    private String orderNumber;
    private Long customerId;
    private String customerName;
    private String customerEmail;

    private BigDecimal subtotal;
    private BigDecimal discount;
    private BigDecimal shippingCharge;
    private BigDecimal tax;
    private BigDecimal totalAmount;

    private OrderStatus orderStatus;
    private PaymentMethod paymentMethod;
    private PaymentStatus paymentStatus;
    private String notes;

    private OrderAddressResponse shippingAddress;
    private OrderAddressResponse billingAddress;
    private List<OrderItemResponse> items;
    private List<OrderStatusHistoryResponse> statusHistory;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
