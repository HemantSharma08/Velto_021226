package com.solecraft.shipping.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.solecraft.common.dto.PagedResponse;
import com.solecraft.shipping.dto.CreateShipmentRequest;
import com.solecraft.shipping.dto.ShipmentResponse;
import com.solecraft.shipping.dto.UpdateShipmentRequest;
import com.solecraft.shipping.entity.ShippingStatus;
import com.solecraft.shipping.service.ShippingService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/manager/shipments")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ORDER_MANAGER')")
public class ManagerShippingController {

    private final ShippingService shippingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentResponse createShipment(@Valid @RequestBody CreateShipmentRequest request) {
        return shippingService.createShipment(request);
    }

    @GetMapping
    public PagedResponse<ShipmentResponse> getAllShipments(
            @RequestParam(required = false) ShippingStatus status,
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        return shippingService.getAllShipments(status, pageable);
    }

    @GetMapping("/{shipmentId}")
    public ShipmentResponse getShipmentById(@PathVariable Long shipmentId) {
        return shippingService.getShipmentById(shipmentId);
    }

    @PutMapping("/{shipmentId}")
    public ShipmentResponse updateShipment(
            @PathVariable Long shipmentId,
            @Valid @RequestBody UpdateShipmentRequest request) {

        return shippingService.updateShipment(shipmentId, request);
    }
}
