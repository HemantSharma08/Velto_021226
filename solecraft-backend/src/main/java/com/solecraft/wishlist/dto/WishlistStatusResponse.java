package com.solecraft.wishlist.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class WishlistStatusResponse {

    private Long productId;
    private boolean inWishlist;

    public WishlistStatusResponse(Long productId, boolean inWishlist) {
        this.productId = productId;
        this.inWishlist = inWishlist;
    }
}
