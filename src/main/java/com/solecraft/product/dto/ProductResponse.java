package com.solecraft.product.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class ProductResponse {

    private Long id;
    private String name;
    private String slug;
    private String description;
    private BigDecimal price;
    private String brand;
    private String status;

    private Long categoryId;
    private String categoryName;

    private List<ProductVariantResponse> variants;
    private List<ProductImageResponse> images;
}