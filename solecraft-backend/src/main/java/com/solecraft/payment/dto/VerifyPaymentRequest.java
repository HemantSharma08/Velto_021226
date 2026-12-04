package com.solecraft.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class VerifyPaymentRequest {

    @NotNull(message = "Payment id is required")
    private Long paymentId;

    @NotBlank(message = "Gateway payment id is required")
    @Size(max = 120)
    private String gatewayPaymentId;

    @Size(max = 256)
    private String gatewaySignature;

    private Boolean simulateFailure;
}
