package com.solecraft.shipping.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.solecraft.shipping.dto.ShipmentResponse;
import com.solecraft.shipping.entity.Shipment;

@Mapper(componentModel = "spring")
public interface ShipmentMapper {

    @Mapping(target = "orderId", source = "order.id")
    @Mapping(target = "orderNumber", source = "order.orderNumber")
    @Mapping(target = "orderStatus", source = "order.orderStatus")
    ShipmentResponse toResponse(Shipment shipment);
}
