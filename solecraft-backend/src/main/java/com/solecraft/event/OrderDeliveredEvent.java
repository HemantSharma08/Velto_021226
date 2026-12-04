package com.solecraft.event;

import lombok.Getter;

@Getter
public class OrderDeliveredEvent {

    private final Long orderId;
    private final String orderNumber;
    private final String trackingId;
    private final String customerEmail;

    public OrderDeliveredEvent(Long orderId, String orderNumber, String trackingId, String customerEmail) {
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.trackingId = trackingId;
        this.customerEmail = customerEmail;
    }
}
