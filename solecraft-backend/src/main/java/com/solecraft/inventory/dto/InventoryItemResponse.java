package com.solecraft.inventory.dto;

import java.math.BigDecimal;

import com.solecraft.inventory.entity.InventoryStockStatus;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class InventoryItemResponse {

    private Long variantId;
    private Long productId;
    private String productName;
    private String productSlug;
    private String brand;
    private String categoryName;
    private String sku;
    private String size;
    private String color;
    private BigDecimal price;
    private BigDecimal effectivePrice;
    private Integer stockQuantity;
    private InventoryStockStatus stockStatus;
    private boolean active;
    private String primaryImageUrl;
}
