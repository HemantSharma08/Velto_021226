package com.solecraft.event;

import lombok.Getter;

@Getter
public class OrderShippedEvent {

    private final Long orderId;
    private final String orderNumber;
    private final String trackingId;
    private final String shippingProvider;
    private final String customerEmail;

    public OrderShippedEvent(
            Long orderId,
            String orderNumber,
            String trackingId,
            String shippingProvider,
            String customerEmail) {
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.trackingId = trackingId;
        this.shippingProvider = shippingProvider;
        this.customerEmail = customerEmail;
    }
}
