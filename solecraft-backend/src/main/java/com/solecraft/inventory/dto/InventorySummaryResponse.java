package com.solecraft.inventory.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class InventorySummaryResponse {

    private long totalVariants;
    private long activeVariants;
    private long inStockCount;
    private long lowStockCount;
    private long outOfStockCount;
    private long totalUnits;
    private BigDecimal totalInventoryValue;
    private int lowStockThreshold;
}
