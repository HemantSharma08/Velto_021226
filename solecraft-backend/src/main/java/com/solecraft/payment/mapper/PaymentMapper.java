package com.solecraft.payment.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.solecraft.payment.dto.PaymentResponse;
import com.solecraft.payment.entity.Payment;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(target = "orderId", source = "order.id")
    @Mapping(target = "orderNumber", source = "order.orderNumber")
    @Mapping(target = "customerId", source = "user.id")
    @Mapping(target = "customerEmail", source = "user.email")
    @Mapping(target = "simulatedMode", expression = "java(\"MOCK_GATEWAY\".equals(payment.getProviderName()))")
    PaymentResponse toResponse(Payment payment);
}
