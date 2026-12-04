package com.solecraft.product.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.solecraft.product.entity.ProductImage;

public interface ProductImageRepository
        extends JpaRepository<ProductImage, Long> {

    List<ProductImage> findByProductIdOrderByDisplayOrderAsc(
        Long productId
    );

    Optional<ProductImage> findByIdAndProductId(Long id, Long productId);
}
