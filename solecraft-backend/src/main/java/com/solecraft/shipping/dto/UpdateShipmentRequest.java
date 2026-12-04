package com.solecraft.shipping.dto;

import java.time.LocalDate;

import com.solecraft.shipping.entity.ShippingStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateShipmentRequest {

    @NotNull(message = "Shipping status is required")
    private ShippingStatus shippingStatus;

    @Size(max = 80)
    private String shippingProvider;

    @Size(max = 80)
    private String trackingId;

    private LocalDate estimatedDeliveryDate;

    @Size(max = 150)
    private String currentLocation;

    @Size(max = 500)
    private String remarks;
}
