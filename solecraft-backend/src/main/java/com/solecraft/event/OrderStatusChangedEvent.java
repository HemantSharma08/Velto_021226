package com.solecraft.event;

import com.solecraft.order.entity.OrderStatus;

import lombok.Getter;

@Getter
public class OrderStatusChangedEvent {

    private final Long orderId;
    private final String orderNumber;
    private final String customerEmail;
    private final OrderStatus previousStatus;
    private final OrderStatus newStatus;

    public OrderStatusChangedEvent(
            Long orderId,
            String orderNumber,
            String customerEmail,
            OrderStatus previousStatus,
            OrderStatus newStatus) {
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.customerEmail = customerEmail;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
    }
}
