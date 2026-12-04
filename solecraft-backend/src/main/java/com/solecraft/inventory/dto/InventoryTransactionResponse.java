package com.solecraft.inventory.dto;

import java.time.LocalDateTime;

import com.solecraft.inventory.entity.StockMovementType;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class InventoryTransactionResponse {

    private Long id;
    private Long variantId;
    private String sku;
    private Long productId;
    private String productName;
    private String size;
    private String color;
    private Integer previousQuantity;
    private Integer quantityChanged;
    private Integer newQuantity;
    private StockMovementType transactionType;
    private String reason;
    private String referenceOrderNumber;
    private String performedByEmail;
    private String performedByName;
    private LocalDateTime createdAt;
}
