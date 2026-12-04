package com.solecraft.product.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.solecraft.product.entity.Product;

public interface ProductRepository
        extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    Optional<Product> findBySlug(String slug);

    Optional<Product> findBySlugAndStatusIgnoreCase(String slug, String status);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    List<Product> findByStatusIgnoreCase(String status);

    List<Product> findByCategoryIdAndStatusIgnoreCase(
        Long categoryId,
        String status
    );

    long countByStatusIgnoreCase(String status);
}
