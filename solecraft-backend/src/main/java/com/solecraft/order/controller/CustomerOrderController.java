package com.solecraft.order.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.solecraft.common.dto.PagedResponse;
import com.solecraft.order.dto.CheckoutRequest;
import com.solecraft.order.dto.OrderReasonRequest;
import com.solecraft.order.dto.OrderResponse;
import com.solecraft.order.dto.OrderSummaryResponse;
import com.solecraft.order.service.OrderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/customer/orders")
@RequiredArgsConstructor
public class CustomerOrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse placeOrder(@Valid @RequestBody CheckoutRequest request) {
        return orderService.checkout(request);
    }

    @GetMapping
    public PagedResponse<OrderSummaryResponse> getMyOrders(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        return orderService.getMyOrders(pageable);
    }

    @GetMapping("/{orderId}")
    public OrderResponse getMyOrder(@PathVariable Long orderId) {
        return orderService.getMyOrderById(orderId);
    }

    @PostMapping("/{orderId}/cancel")
    public OrderResponse cancelMyOrder(
            @PathVariable Long orderId,
            @Valid @RequestBody OrderReasonRequest request) {

        return orderService.cancelMyOrder(orderId, request.getReason());
    }

    @PostMapping("/{orderId}/return")
    public OrderResponse requestReturn(
            @PathVariable Long orderId,
            @Valid @RequestBody OrderReasonRequest request) {

        return orderService.requestReturn(orderId, request.getReason());
    }
}
