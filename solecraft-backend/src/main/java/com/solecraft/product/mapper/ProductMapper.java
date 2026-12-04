package com.solecraft.product.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.solecraft.product.dto.ProductRequest;
import com.solecraft.product.dto.ProductResponse;
import com.solecraft.product.entity.Product;
import com.solecraft.product.entity.ProductVariant;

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
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "featured", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Product toEntity(ProductRequest request);

    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "totalStock", expression = "java(calculateTotalStock(product.getVariants()))")
    ProductResponse toResponse(Product product);

    default int calculateTotalStock(List<ProductVariant> variants) {
        if (variants == null || variants.isEmpty()) {
            return 0;
        }
        return variants.stream()
                .filter(ProductVariant::isActive)
                .mapToInt(v -> v.getStockQuantity() != null ? v.getStockQuantity() : 0)
                .sum();
    }
}
