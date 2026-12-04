package com.solecraft.wishlist.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class WishlistItemResponse {

    private Long id;
    private Long productId;
    private String productName;
    private String productSlug;
    private String brand;
    private BigDecimal price;
    private String status;
    private boolean inStock;
    private String primaryImageUrl;
    private LocalDateTime addedAt;
}
