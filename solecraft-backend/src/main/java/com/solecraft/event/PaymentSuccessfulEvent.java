package com.solecraft.event;

import java.math.BigDecimal;

import lombok.Getter;

@Getter
public class PaymentSuccessfulEvent {

    private final Long paymentId;
    private final String paymentNumber;
    private final String orderNumber;
    private final String customerEmail;
    private final BigDecimal amount;

    public PaymentSuccessfulEvent(
            Long paymentId,
            String paymentNumber,
            String orderNumber,
            String customerEmail,
            BigDecimal amount) {
        this.paymentId = paymentId;
        this.paymentNumber = paymentNumber;
        this.orderNumber = orderNumber;
        this.customerEmail = customerEmail;
        this.amount = amount;
    }
}
