package com.solecraft.event;

import lombok.Getter;

@Getter
public class OrderCancelledEvent {

    private final Long orderId;
    private final String orderNumber;
    private final String customerEmail;
    private final String reason;

    public OrderCancelledEvent(Long orderId, String orderNumber, String customerEmail, String reason) {
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.customerEmail = customerEmail;
        this.reason = reason;
    }
}
