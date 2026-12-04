package com.solecraft.product.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class ProductImageResponse {

    private Long id;
    private String imageUrl;
    private String altText;
    private boolean primaryImage;
    private Integer displayOrder;
}