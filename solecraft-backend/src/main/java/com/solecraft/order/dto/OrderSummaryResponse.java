package com.solecraft.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.solecraft.order.entity.OrderStatus;
import com.solecraft.payment.entity.PaymentMethod;
import com.solecraft.payment.entity.PaymentStatus;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class OrderSummaryResponse {

    private Long id;
    private String orderNumber;
    private Long customerId;
    private String customerName;
    private String customerEmail;
    private BigDecimal totalAmount;
    private OrderStatus orderStatus;
    private PaymentMethod paymentMethod;
    private PaymentStatus paymentStatus;
    private int itemCount;
    private LocalDateTime createdAt;
}
