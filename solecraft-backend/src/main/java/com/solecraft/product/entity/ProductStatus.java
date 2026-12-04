package com.solecraft.product.entity;

import com.solecraft.exception.BadRequestException;

public enum ProductStatus {
    ACTIVE,
    INACTIVE,
    DRAFT;

    public static String normalize(String status) {
        if (status == null || status.isBlank()) {
            return ACTIVE.name();
        }
        try {
            return ProductStatus.valueOf(status.trim().toUpperCase()).name();
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(
                    "Invalid product status '" + status + "'. Allowed values: ACTIVE, INACTIVE, DRAFT."
            );
        }
    }
}
