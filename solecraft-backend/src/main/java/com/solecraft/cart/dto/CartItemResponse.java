package com.solecraft.cart.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CartItemResponse {

    private Long id;
    private Long variantId;
    private Long productId;
    private String productName;
    private String productSlug;
    private String brand;
    private String sku;
    private String size;
    private String color;
    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal lineTotal;
    private Integer availableStock;
    private boolean available;
    private String primaryImageUrl;
}
