package com.solecraft.shipping.entity;

public enum ShippingStatus {
    LABEL_CREATED,
    PICKED_UP,
    IN_TRANSIT,
    OUT_FOR_DELIVERY,
    DELIVERED,
    FAILED_ATTEMPT,
    RETURNED_TO_ORIGIN
}
