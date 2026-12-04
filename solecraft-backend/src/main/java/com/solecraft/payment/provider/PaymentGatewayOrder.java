package com.solecraft.payment.provider;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentGatewayOrder {

    private String providerName;
    private String gatewayOrderId;
    private BigDecimal amount;
    private String currency;
    private boolean simulatedMode;
    private String keyId;
}
