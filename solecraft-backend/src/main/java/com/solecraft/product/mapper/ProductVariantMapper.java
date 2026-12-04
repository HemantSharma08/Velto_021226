package com.solecraft.product.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.solecraft.product.dto.ProductVariantRequest;
import com.solecraft.product.dto.ProductVariantResponse;
import com.solecraft.product.entity.ProductVariant;

@Mapper(componentModel = "spring")
public interface ProductVariantMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", ignore = true)
    @Mapping(target = "stockQuantity", expression = "java(request.getStockQuantity() != null ? request.getStockQuantity() : 0)")
    @Mapping(target = "active", expression = "java(request.getActive() != null ? request.getActive() : true)")
    ProductVariant toEntity(ProductVariantRequest request);

    @Mapping(target = "effectivePrice", expression = "java(variant.getEffectivePrice())")
    ProductVariantResponse toResponse(ProductVariant variant);
}
