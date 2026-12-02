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
    @Mapping(target = "active", constant = "true")
    ProductVariant toEntity(ProductVariantRequest request);

    ProductVariantResponse toResponse(ProductVariant variant);
}