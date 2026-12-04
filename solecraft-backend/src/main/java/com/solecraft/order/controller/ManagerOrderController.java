package com.solecraft.order.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.solecraft.common.dto.PagedResponse;
import com.solecraft.order.dto.OrderResponse;
import com.solecraft.order.dto.OrderSummaryResponse;
import com.solecraft.order.dto.UpdateOrderStatusRequest;
import com.solecraft.order.entity.OrderStatus;
import com.solecraft.order.service.OrderService;
import com.solecraft.payment.entity.PaymentStatus;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/manager/orders")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ORDER_MANAGER')")
public class ManagerOrderController {

    private final OrderService orderService;

    @GetMapping
    public PagedResponse<OrderSummaryResponse> getOrders(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) PaymentStatus paymentStatus,
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        return orderService.searchOrders(keyword, status, paymentStatus, pageable);
    }

    @GetMapping("/{orderId}")
    public OrderResponse getOrderById(@PathVariable Long orderId) {
        return orderService.getOrderById(orderId);
    }

    @PutMapping("/{orderId}/status")
    public OrderResponse updateOrderStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request) {

        return orderService.updateOrderStatus(orderId, request);
    }

    @PatchMapping("/{orderId}/status")
    public OrderResponse patchOrderStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request) {

        return orderService.updateOrderStatus(orderId, request);
    }
}
