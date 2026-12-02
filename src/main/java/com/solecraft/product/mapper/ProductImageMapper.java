package com.solecraft.product.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.solecraft.product.dto.ProductImageRequest;
import com.solecraft.product.dto.ProductImageResponse;
import com.solecraft.product.entity.ProductImage;

@Mapper(componentModel = "spring")
public interface ProductImageMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", ignore = true)
    ProductImage toEntity(ProductImageRequest request);

    ProductImageResponse toResponse(ProductImage image);
}