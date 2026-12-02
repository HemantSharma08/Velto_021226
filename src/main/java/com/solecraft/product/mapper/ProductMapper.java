package com.solecraft.product.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.solecraft.product.dto.ProductRequest;
import com.solecraft.product.dto.ProductResponse;
import com.solecraft.product.entity.Product;

@Mapper(
    componentModel = "spring",
    uses = {
        ProductVariantMapper.class,
        ProductImageMapper.class
    }
)
public interface ProductMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "variants", ignore = true)
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "status", constant = "ACTIVE")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Product toEntity(ProductRequest request);

    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    ProductResponse toResponse(Product product);
}