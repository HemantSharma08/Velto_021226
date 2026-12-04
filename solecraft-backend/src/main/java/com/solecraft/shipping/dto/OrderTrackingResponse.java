package com.solecraft.shipping.dto;

import java.util.List;

import com.solecraft.order.dto.OrderAddressResponse;
import com.solecraft.order.dto.OrderStatusHistoryResponse;
import com.solecraft.order.entity.OrderStatus;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class OrderTrackingResponse {

    private Long orderId;
    private String orderNumber;
    private OrderStatus orderStatus;
    private boolean shipmentCreated;
    private ShipmentResponse shipment;
    private OrderAddressResponse shippingAddress;
    private List<OrderStatusHistoryResponse> statusHistory;
}
