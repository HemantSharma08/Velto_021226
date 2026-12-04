package com.solecraft.inventory.repository;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.solecraft.inventory.entity.InventoryTransaction;
import com.solecraft.inventory.entity.StockMovementType;

import jakarta.persistence.criteria.Predicate;

public final class InventoryTransactionSpecification {

    private InventoryTransactionSpecification() {
    }

    public static Specification<InventoryTransaction> withFilters(
            Long variantId,
            Long productId,
            String sku,
            StockMovementType transactionType) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (variantId != null) {
                predicates.add(cb.equal(root.get("productVariant").get("id"), variantId));
            }
            if (productId != null) {
                predicates.add(cb.equal(root.get("productVariant").get("product").get("id"), productId));
            }
            if (sku != null && !sku.isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(root.get("productVariant").get("sku")),
                        sku.trim().toLowerCase()
                ));
            }
            if (transactionType != null) {
                predicates.add(cb.equal(root.get("transactionType"), transactionType));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
