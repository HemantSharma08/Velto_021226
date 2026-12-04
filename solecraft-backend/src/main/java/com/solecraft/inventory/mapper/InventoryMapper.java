package com.solecraft.inventory.mapper;

import java.util.List;

import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.solecraft.inventory.dto.InventoryItemResponse;
import com.solecraft.inventory.dto.InventoryTransactionResponse;
import com.solecraft.inventory.entity.InventoryStockStatus;
import com.solecraft.inventory.entity.InventoryTransaction;
import com.solecraft.product.entity.ProductImage;
import com.solecraft.product.entity.ProductVariant;

@Mapper(componentModel = "spring")
public interface InventoryMapper {

    @Mapping(target = "variantId", source = "id")
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "productSlug", source = "product.slug")
    @Mapping(target = "brand", source = "product.brand")
    @Mapping(target = "categoryName", source = "product.category.name")
    @Mapping(target = "effectivePrice", expression = "java(variant.getEffectivePrice())")
    @Mapping(target = "stockStatus", expression = "java(resolveStockStatus(variant.getStockQuantity(), lowStockThreshold))")
    @Mapping(target = "primaryImageUrl", expression = "java(resolvePrimaryImageUrl(variant.getProduct() != null ? variant.getProduct().getImages() : null))")
    InventoryItemResponse toItemResponse(ProductVariant variant, @Context int lowStockThreshold);

    @Mapping(target = "variantId", source = "productVariant.id")
    @Mapping(target = "sku", source = "productVariant.sku")
    @Mapping(target = "productId", source = "productVariant.product.id")
    @Mapping(target = "productName", source = "productVariant.product.name")
    @Mapping(target = "size", source = "productVariant.size")
    @Mapping(target = "color", source = "productVariant.color")
    @Mapping(target = "performedByEmail", source = "performedBy.email")
    @Mapping(target = "performedByName", source = "performedBy.name")
    InventoryTransactionResponse toTransactionResponse(InventoryTransaction transaction);

    default InventoryStockStatus resolveStockStatus(Integer stockQuantity, int threshold) {
        int qty = stockQuantity != null ? stockQuantity : 0;
        if (qty <= 0) {
            return InventoryStockStatus.OUT_OF_STOCK;
        }
        if (qty <= threshold) {
            return InventoryStockStatus.LOW_STOCK;
        }
        return InventoryStockStatus.IN_STOCK;
    }

    default String resolvePrimaryImageUrl(List<ProductImage> images) {
        if (images == null || images.isEmpty()) {
            return null;
        }
        return images.stream()
                .filter(ProductImage::isPrimaryImage)
                .map(ProductImage::getImageUrl)
                .findFirst()
                .orElse(images.get(0).getImageUrl());
    }
}
