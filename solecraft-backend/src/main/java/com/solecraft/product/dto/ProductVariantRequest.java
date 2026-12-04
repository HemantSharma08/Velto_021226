package com.solecraft.product.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ProductVariantRequest {

    private Long id;

    @NotBlank(message = "SKU is required")
    @Size(max = 50)
    private String sku;

    @NotBlank(message = "Size is required")
    @Size(max = 20)
    private String size;

    @NotBlank(message = "Color is required")
    @Size(max = 50)
    private String color;

    @DecimalMin(value = "0.01", message = "Variant price must be greater than zero")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal price;

    @Min(value = 0, message = "Stock quantity cannot be negative")
    private Integer stockQuantity;

    private Boolean active;
}
