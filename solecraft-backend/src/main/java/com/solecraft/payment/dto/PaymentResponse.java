package com.solecraft.payment.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.solecraft.payment.entity.PaymentMethod;
import com.solecraft.payment.entity.PaymentStatus;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PaymentResponse {

    private Long id;
    private String paymentNumber;
    private Long orderId;
    private String orderNumber;
    private Long customerId;
    private String customerEmail;
    private PaymentMethod paymentMethod;
    private PaymentStatus paymentStatus;
    private BigDecimal amount;
    private String currency;
    private String providerName;
    private String gatewayOrderId;
    private String gatewayPaymentId;
    private boolean simulatedMode;
    private String failureReason;
    private String refundReference;
    private BigDecimal refundedAmount;
    private LocalDateTime paidAt;
    private LocalDateTime refundedAt;
    private LocalDateTime createdAt;
}
