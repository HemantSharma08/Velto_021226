package com.solecraft.order.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.solecraft.order.dto.OrderAddressResponse;
import com.solecraft.order.dto.OrderItemResponse;
import com.solecraft.order.dto.OrderResponse;
import com.solecraft.order.dto.OrderStatusHistoryResponse;
import com.solecraft.order.dto.OrderSummaryResponse;
import com.solecraft.order.entity.Order;
import com.solecraft.order.entity.OrderAddress;
import com.solecraft.order.entity.OrderItem;
import com.solecraft.order.entity.OrderStatusHistory;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(target = "customerId", source = "user.id")
    @Mapping(target = "customerName", source = "user.name")
    @Mapping(target = "customerEmail", source = "user.email")
    OrderResponse toResponse(Order order);

    @Mapping(target = "customerId", source = "user.id")
    @Mapping(target = "customerName", source = "user.name")
    @Mapping(target = "customerEmail", source = "user.email")
    @Mapping(target = "itemCount", expression = "java(order.getItems() != null ? order.getItems().size() : 0)")
    OrderSummaryResponse toSummaryResponse(Order order);

    OrderAddressResponse toAddressResponse(OrderAddress address);

    OrderItemResponse toItemResponse(OrderItem item);

    OrderStatusHistoryResponse toHistoryResponse(OrderStatusHistory history);
}
