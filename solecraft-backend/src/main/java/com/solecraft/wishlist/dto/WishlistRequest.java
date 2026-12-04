package com.solecraft.wishlist.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class WishlistRequest {

    @NotNull(message = "Product id is required")
    private Long productId;
}
