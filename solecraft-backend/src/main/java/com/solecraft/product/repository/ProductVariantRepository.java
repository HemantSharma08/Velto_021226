package com.solecraft.product.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.solecraft.product.entity.ProductVariant;

import jakarta.persistence.LockModeType;

public interface ProductVariantRepository
        extends JpaRepository<ProductVariant, Long>, JpaSpecificationExecutor<ProductVariant> {

    List<ProductVariant> findByProductId(Long productId);

    Optional<ProductVariant> findByIdAndProductId(Long id, Long productId);

    Optional<ProductVariant> findBySkuIgnoreCase(String sku);

    boolean existsBySku(String sku);

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

    Optional<ProductVariant> findByProductIdAndSizeIgnoreCaseAndColorIgnoreCase(
            Long productId,
            String size,
            String color
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM ProductVariant v WHERE v.id = :id")
    Optional<ProductVariant> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM ProductVariant v WHERE LOWER(v.sku) = LOWER(:sku)")
    Optional<ProductVariant> findBySkuIgnoreCaseForUpdate(@Param("sku") String sku);

    long countByActiveTrue();

    long countByActiveTrueAndStockQuantity(Integer stockQuantity);

    long countByActiveTrueAndStockQuantityBetween(Integer min, Integer max);

    long countByActiveTrueAndStockQuantityGreaterThan(Integer threshold);

    @Query("SELECT COALESCE(SUM(v.stockQuantity), 0) FROM ProductVariant v WHERE v.active = true")
    long sumActiveStockQuantity();

    @Query("""
            SELECT COALESCE(SUM(COALESCE(v.price, p.price) * v.stockQuantity), 0)
            FROM ProductVariant v
            JOIN v.product p
            WHERE v.active = true
            """)
    java.math.BigDecimal calculateActiveInventoryValue();
}
