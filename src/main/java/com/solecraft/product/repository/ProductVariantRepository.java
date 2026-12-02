package com.solecraft.product.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.solecraft.product.entity.ProductVariant;

public interface ProductVariantRepository
        extends JpaRepository<ProductVariant, Long> {

    List<ProductVariant> findByProductId(Long productId);

    boolean existsBySku(String sku);
}