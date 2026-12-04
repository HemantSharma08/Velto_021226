package com.solecraft.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class ProductImageRequest {

    @NotBlank(message = "Image URL is required")
    @Size(max = 1000)
    private String imageUrl;

    @Size(max = 200)
    private String altText;

    private boolean primaryImage;

    private Integer displayOrder;
}