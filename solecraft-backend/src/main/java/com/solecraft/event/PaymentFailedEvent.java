package com.solecraft.event;

import lombok.Getter;

@Getter
public class PaymentFailedEvent {

    private final Long paymentId;
    private final String paymentNumber;
    private final String orderNumber;
    private final String customerEmail;
    private final String reason;

    public PaymentFailedEvent(
            Long paymentId,
            String paymentNumber,
            String orderNumber,
            String customerEmail,
            String reason) {
        this.paymentId = paymentId;
        this.paymentNumber = paymentNumber;
        this.orderNumber = orderNumber;
        this.customerEmail = customerEmail;
        this.reason = reason;
    }
}
