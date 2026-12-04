package com.solecraft.product.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ProductSearchCriteria {

    private String keyword;
    private Long categoryId;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private String size;
    private String color;
    private String brand;
    private String status;
    private Boolean featured;
    private Boolean inStockOnly;
    private Boolean activeCategoryOnly;
}
