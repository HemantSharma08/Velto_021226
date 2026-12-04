package com.solecraft.wishlist.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.solecraft.product.entity.Product;
import com.solecraft.product.entity.ProductImage;
import com.solecraft.product.entity.ProductVariant;
import com.solecraft.wishlist.dto.WishlistItemResponse;
import com.solecraft.wishlist.entity.WishlistItem;

@Mapper(componentModel = "spring")
public interface WishlistMapper {

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "productSlug", source = "product.slug")
    @Mapping(target = "brand", source = "product.brand")
    @Mapping(target = "price", source = "product.price")
    @Mapping(target = "status", source = "product.status")
    @Mapping(target = "inStock", expression = "java(isInStock(item.getProduct()))")
    @Mapping(target = "primaryImageUrl", expression = "java(resolvePrimaryImageUrl(item.getProduct()))")
    @Mapping(target = "addedAt", source = "createdAt")
    WishlistItemResponse toItemResponse(WishlistItem item);

    default boolean isInStock(Product product) {
        if (product == null || product.getVariants() == null) {
            return false;
        }
        return product.getVariants().stream()
                .anyMatch(v -> v.isActive() && v.getStockQuantity() != null && v.getStockQuantity() > 0);
    }

    default String resolvePrimaryImageUrl(Product product) {
        if (product == null || product.getImages() == null || product.getImages().isEmpty()) {
            return null;
        }
        List<ProductImage> images = product.getImages();
        return images.stream()
                .filter(ProductImage::isPrimaryImage)
                .map(ProductImage::getImageUrl)
                .findFirst()
                .orElse(images.get(0).getImageUrl());
    }
}
