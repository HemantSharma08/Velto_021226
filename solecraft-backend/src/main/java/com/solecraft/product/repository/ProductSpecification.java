package com.solecraft.product.repository;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.solecraft.product.dto.ProductSearchCriteria;
import com.solecraft.product.entity.Product;
import com.solecraft.product.entity.ProductVariant;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;

public final class ProductSpecification {

    private ProductSpecification() {
    }

    public static Specification<Product> withCriteria(ProductSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (criteria.getKeyword() != null && !criteria.getKeyword().isBlank()) {
                String pattern = "%" + criteria.getKeyword().trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("shortDescription"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("brand"), "")), pattern),
                        cb.like(cb.lower(root.get("slug")), pattern)
                ));
            }

            if (criteria.getCategoryId() != null) {
                predicates.add(cb.equal(root.get("category").get("id"), criteria.getCategoryId()));
            }

            if (Boolean.TRUE.equals(criteria.getActiveCategoryOnly())) {
                predicates.add(cb.isTrue(root.get("category").get("active")));
            }

            if (criteria.getMinPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), criteria.getMinPrice()));
            }

            if (criteria.getMaxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), criteria.getMaxPrice()));
            }

            if (criteria.getBrand() != null && !criteria.getBrand().isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(root.get("brand")),
                        criteria.getBrand().trim().toLowerCase()
                ));
            }

            if (criteria.getStatus() != null && !criteria.getStatus().isBlank()) {
                predicates.add(cb.equal(
                        cb.upper(root.get("status")),
                        criteria.getStatus().trim().toUpperCase()
                ));
            }

            if (criteria.getFeatured() != null) {
                predicates.add(cb.equal(root.get("featured"), criteria.getFeatured()));
            }

            boolean needsVariantJoin =
                    (criteria.getSize() != null && !criteria.getSize().isBlank())
                    || (criteria.getColor() != null && !criteria.getColor().isBlank())
                    || Boolean.TRUE.equals(criteria.getInStockOnly());

            if (needsVariantJoin) {
                if (query != null) {
                    query.distinct(true);
                }
                Join<Product, ProductVariant> variantJoin = root.join("variants", JoinType.INNER);
                predicates.add(cb.isTrue(variantJoin.get("active")));

                if (criteria.getSize() != null && !criteria.getSize().isBlank()) {
                    predicates.add(cb.equal(
                            cb.lower(variantJoin.get("size")),
                            criteria.getSize().trim().toLowerCase()
                    ));
                }

                if (criteria.getColor() != null && !criteria.getColor().isBlank()) {
                    predicates.add(cb.equal(
                            cb.lower(variantJoin.get("color")),
                            criteria.getColor().trim().toLowerCase()
                    ));
                }

                if (Boolean.TRUE.equals(criteria.getInStockOnly())) {
                    predicates.add(cb.greaterThan(variantJoin.get("stockQuantity"), 0));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
