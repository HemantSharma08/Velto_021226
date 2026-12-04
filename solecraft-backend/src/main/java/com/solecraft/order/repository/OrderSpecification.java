package com.solecraft.order.repository;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.solecraft.order.entity.Order;
import com.solecraft.order.entity.OrderStatus;
import com.solecraft.payment.entity.PaymentStatus;

import jakarta.persistence.criteria.Predicate;

public final class OrderSpecification {

    private OrderSpecification() {
    }

    public static Specification<Order> withFilters(
            String keyword,
            OrderStatus orderStatus,
            PaymentStatus paymentStatus,
            Long userId) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("orderNumber")), pattern),
                        cb.like(cb.lower(root.get("user").get("email")), pattern),
                        cb.like(cb.lower(root.get("user").get("name")), pattern)
                ));
            }
            if (orderStatus != null) {
                predicates.add(cb.equal(root.get("orderStatus"), orderStatus));
            }
            if (paymentStatus != null) {
                predicates.add(cb.equal(root.get("paymentStatus"), paymentStatus));
            }
            if (userId != null) {
                predicates.add(cb.equal(root.get("user").get("id"), userId));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
