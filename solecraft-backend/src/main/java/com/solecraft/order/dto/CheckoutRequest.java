package com.solecraft.order.dto;

import com.solecraft.address.dto.AddressRequest;
import com.solecraft.payment.entity.PaymentMethod;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CheckoutRequest {

    private Long shippingAddressId;

    @Valid
    private AddressRequest shippingAddress;

    private Long billingAddressId;

    @Valid
    private AddressRequest billingAddress;

    @NotNull(message = "Payment method is required (COD or ONLINE)")
    private PaymentMethod paymentMethod;

    @Size(max = 100, message = "Idempotency key cannot exceed 100 characters")
    private String idempotencyKey;

    @Size(max = 500, message = "Order notes cannot exceed 500 characters")
    private String notes;
}
