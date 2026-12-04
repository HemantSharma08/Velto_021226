package com.solecraft.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RefundPaymentRequest {

    @NotBlank(message = "Refund reason is required")
    @Size(max = 500)
    private String reason;

    @Size(max = 120)
    private String refundReference;
}
