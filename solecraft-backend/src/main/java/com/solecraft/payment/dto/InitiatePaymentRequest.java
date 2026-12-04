package com.solecraft.payment.dto;

import com.solecraft.payment.entity.PaymentMethod;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class InitiatePaymentRequest {

    @NotNull(message = "Order id is required")
    private Long orderId;

    private PaymentMethod paymentMethod;
}
