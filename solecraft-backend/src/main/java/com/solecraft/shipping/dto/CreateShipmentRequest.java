package com.solecraft.shipping.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateShipmentRequest {

    @NotNull(message = "Order id is required")
    private Long orderId;

    @NotBlank(message = "Shipping provider is required")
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
