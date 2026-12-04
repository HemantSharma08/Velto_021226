package com.solecraft.product.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ProductRequest {

    @NotBlank(message = "Product name is required")
    @Size(max = 150)
    private String name;

    @NotBlank(message = "Product slug is required")
    @Size(max = 100)
    private String slug;

    @Size(max = 500)
    private String shortDescription;

    @Size(max = 2000)
    private String description;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than zero")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal price;

    @Size(max = 50)
    private String brand;

    @NotNull(message = "Category is required")
    @Positive
    private Long categoryId;

    private Boolean featured;

    private String status;

    @Valid
    @NotEmpty(message = "At least one product variant is required")
    private List<ProductVariantRequest> variants = new ArrayList<>();

    @Valid
    private List<ProductImageRequest> images = new ArrayList<>();
}
