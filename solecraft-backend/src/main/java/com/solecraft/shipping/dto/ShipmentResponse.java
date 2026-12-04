package com.solecraft.shipping.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.solecraft.order.entity.OrderStatus;
import com.solecraft.shipping.entity.ShippingStatus;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ShipmentResponse {

    private Long id;
    private Long orderId;
    private String orderNumber;
    private OrderStatus orderStatus;
    private String trackingId;
    private String shippingProvider;
    private ShippingStatus shippingStatus;
    private LocalDate estimatedDeliveryDate;
    private LocalDateTime shippedAt;
    private LocalDateTime deliveredAt;
    private String currentLocation;
    private String remarks;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
