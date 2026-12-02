package com.solecraft.product.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.solecraft.product.entity.Product;

public interface ProductRepository
        extends JpaRepository<Product, Long> {

    Optional<Product> findBySlug(String slug);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    List<Product> findByStatusIgnoreCase(String status);

    List<Product> findByCategoryIdAndStatusIgnoreCase(
        Long categoryId,
        String status
    );
}