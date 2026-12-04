package com.solecraft.wishlist.dto;

import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class WishlistResponse {

    private Long id;
    private int totalItems;
    private List<WishlistItemResponse> items;
}
