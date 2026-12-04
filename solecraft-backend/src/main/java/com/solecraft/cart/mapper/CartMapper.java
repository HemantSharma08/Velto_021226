package com.solecraft.cart.mapper;

import java.math.BigDecimal;
import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.solecraft.cart.dto.CartItemResponse;
import com.solecraft.cart.entity.CartItem;
import com.solecraft.product.entity.Product;
import com.solecraft.product.entity.ProductImage;
import com.solecraft.product.entity.ProductStatus;
import com.solecraft.product.entity.ProductVariant;

@Mapper(componentModel = "spring")
public interface CartMapper {

    @Mapping(target = "variantId", source = "productVariant.id")
    @Mapping(target = "productId", source = "productVariant.product.id")
    @Mapping(target = "productName", source = "productVariant.product.name")
    @Mapping(target = "productSlug", source = "productVariant.product.slug")
    @Mapping(target = "brand", source = "productVariant.product.brand")
    @Mapping(target = "sku", source = "productVariant.sku")
    @Mapping(target = "size", source = "productVariant.size")
    @Mapping(target = "color", source = "productVariant.color")
    @Mapping(target = "unitPrice", expression = "java(resolveUnitPrice(item))")
    @Mapping(target = "lineTotal", expression = "java(resolveLineTotal(item))")
    @Mapping(target = "availableStock", source = "productVariant.stockQuantity")
    @Mapping(target = "available", expression = "java(isAvailable(item))")
    @Mapping(target = "primaryImageUrl", expression = "java(resolvePrimaryImageUrl(item))")
    CartItemResponse toItemResponse(CartItem item);

    default BigDecimal resolveUnitPrice(CartItem item) {
        if (item.getProductVariant() == null || item.getProductVariant().getEffectivePrice() == null) {
            return BigDecimal.ZERO;
        }
        return item.getProductVariant().getEffectivePrice();
    }

    default BigDecimal resolveLineTotal(CartItem item) {
        int qty = item.getQuantity() != null ? item.getQuantity() : 0;
        return resolveUnitPrice(item).multiply(BigDecimal.valueOf(qty));
    }

    default boolean isAvailable(CartItem item) {
        ProductVariant v = item.getProductVariant();
        if (v == null || !v.isActive()) {
            return false;
        }
        Product p = v.getProduct();
        if (p == null || !ProductStatus.ACTIVE.name().equalsIgnoreCase(p.getStatus())) {
            return false;
        }
        if (p.getCategory() == null || !p.getCategory().isActive()) {
            return false;
        }
        int stock = v.getStockQuantity() != null ? v.getStockQuantity() : 0;
        int qty = item.getQuantity() != null ? item.getQuantity() : 0;
        return stock >= qty && qty > 0;
    }

    default String resolvePrimaryImageUrl(CartItem item) {
        if (item.getProductVariant() == null || item.getProductVariant().getProduct() == null) {
            return null;
        }
        List<ProductImage> images = item.getProductVariant().getProduct().getImages();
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
