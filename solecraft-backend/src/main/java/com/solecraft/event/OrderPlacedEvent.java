package com.solecraft.event;

import java.math.BigDecimal;

import com.solecraft.payment.entity.PaymentMethod;

import lombok.Getter;

@Getter
public class OrderPlacedEvent {

    private final Long orderId;
    private final String orderNumber;
    private final String customerEmail;
    private final BigDecimal totalAmount;
    private final PaymentMethod paymentMethod;

    public OrderPlacedEvent(
            Long orderId,
            String orderNumber,
            String customerEmail,
            BigDecimal totalAmount,
            PaymentMethod paymentMethod) {
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.customerEmail = customerEmail;
        this.totalAmount = totalAmount;
        this.paymentMethod = paymentMethod;
    }
}
