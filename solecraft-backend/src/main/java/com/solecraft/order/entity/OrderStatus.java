package com.solecraft.order.entity;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum OrderStatus {
    PENDING,
    CONFIRMED,
    PROCESSING,
    PACKED,
    SHIPPED,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED,
    RETURN_REQUESTED,
    RETURNED;

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS =
            new EnumMap<>(OrderStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(PENDING, EnumSet.of(CONFIRMED, PROCESSING, CANCELLED));
        ALLOWED_TRANSITIONS.put(CONFIRMED, EnumSet.of(PROCESSING, PACKED, CANCELLED));
        ALLOWED_TRANSITIONS.put(PROCESSING, EnumSet.of(PACKED, CANCELLED));
        ALLOWED_TRANSITIONS.put(PACKED, EnumSet.of(SHIPPED, CANCELLED));
        ALLOWED_TRANSITIONS.put(SHIPPED, EnumSet.of(OUT_FOR_DELIVERY));
        ALLOWED_TRANSITIONS.put(OUT_FOR_DELIVERY, EnumSet.of(DELIVERED));
        ALLOWED_TRANSITIONS.put(DELIVERED, EnumSet.of(RETURN_REQUESTED));
        ALLOWED_TRANSITIONS.put(RETURN_REQUESTED, EnumSet.of(RETURNED));
        ALLOWED_TRANSITIONS.put(CANCELLED, EnumSet.noneOf(OrderStatus.class));
        ALLOWED_TRANSITIONS.put(RETURNED, EnumSet.noneOf(OrderStatus.class));
    }

    public boolean canTransitionTo(OrderStatus target) {
        if (target == null) {
            return false;
        }
        return ALLOWED_TRANSITIONS.getOrDefault(this, EnumSet.noneOf(OrderStatus.class))
                .contains(target);
    }

    public boolean isCancellableByCustomer() {
        return this == PENDING || this == CONFIRMED || this == PROCESSING || this == PACKED;
    }

    public boolean requiresStockRestoration() {
        return this == CANCELLED || this == RETURNED;
    }
}
