package com.solecraft.event;

import lombok.Getter;

@Getter
public class LowStockEvent {

    private final Long variantId;
    private final Long productId;
    private final String productName;
    private final String sku;
    private final String size;
    private final String color;
    private final int currentStock;
    private final int threshold;

    public LowStockEvent(
            Long variantId,
            Long productId,
            String productName,
            String sku,
            String size,
            String color,
            int currentStock,
            int threshold) {
        this.variantId = variantId;
        this.productId = productId;
        this.productName = productName;
        this.sku = sku;
        this.size = size;
        this.color = color;
        this.currentStock = currentStock;
        this.threshold = threshold;
    }
}
