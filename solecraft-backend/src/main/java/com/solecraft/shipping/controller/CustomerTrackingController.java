package com.solecraft.shipping.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.solecraft.shipping.dto.OrderTrackingResponse;
import com.solecraft.shipping.service.ShippingService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/customer/orders")
@RequiredArgsConstructor
public class CustomerTrackingController {

    private final ShippingService shippingService;

    @GetMapping("/{orderId}/tracking")
    public OrderTrackingResponse trackOrder(@PathVariable Long orderId) {
        return shippingService.trackMyOrder(orderId);
    }
}
