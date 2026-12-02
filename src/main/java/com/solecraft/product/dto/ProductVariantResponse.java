package com.solecraft.product.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class ProductVariantResponse {

    private Long id;
    private String sku;
    private String size;
    private String color;
    private boolean active;
}