package com.solecraft.inventory.repository;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.solecraft.inventory.entity.InventoryStockStatus;
import com.solecraft.product.entity.ProductVariant;

import jakarta.persistence.criteria.Predicate;

public final class InventorySpecification {

    private InventorySpecification() {
    }

    public static Specification<ProductVariant> withFilters(
            String keyword,
            Long categoryId,
            String brand,
            String shoeSize,
            Boolean activeOnly,
            InventoryStockStatus stockStatus,
            int lowStockThreshold) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("sku")), pattern),
                        cb.like(cb.lower(root.get("product").get("name")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("product").get("brand"), "")), pattern),
                        cb.like(cb.lower(root.get("color")), pattern)
                ));
            }

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("product").get("category").get("id"), categoryId));
            }

            if (brand != null && !brand.isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(cb.coalesce(root.get("product").get("brand"), "")),
                        brand.trim().toLowerCase()
                ));
            }

            if (shoeSize != null && !shoeSize.isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(root.get("size")),
                        shoeSize.trim().toLowerCase()
                ));
            }

            if (Boolean.TRUE.equals(activeOnly)) {
                predicates.add(cb.isTrue(root.get("active")));
            }

            if (stockStatus != null) {
                switch (stockStatus) {
                    case OUT_OF_STOCK -> predicates.add(cb.equal(root.get("stockQuantity"), 0));
                    case LOW_STOCK -> predicates.add(cb.and(
                            cb.greaterThan(root.get("stockQuantity"), 0),
                            cb.lessThanOrEqualTo(root.get("stockQuantity"), lowStockThreshold)
                    ));
                    case IN_STOCK -> predicates.add(cb.greaterThan(root.get("stockQuantity"), lowStockThreshold));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
