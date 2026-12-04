package com.solecraft.wishlist.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.solecraft.wishlist.dto.WishlistRequest;
import com.solecraft.wishlist.dto.WishlistResponse;
import com.solecraft.wishlist.dto.WishlistStatusResponse;
import com.solecraft.wishlist.service.WishlistService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/customer/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;

    @GetMapping
    public WishlistResponse getMyWishlist() {
        return wishlistService.getMyWishlist();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WishlistResponse addProduct(@Valid @RequestBody WishlistRequest request) {
        return wishlistService.addProduct(request.getProductId());
    }

    @DeleteMapping("/{productId}")
    public WishlistResponse removeProduct(@PathVariable Long productId) {
        return wishlistService.removeProduct(productId);
    }

    @GetMapping("/status/{productId}")
    public WishlistStatusResponse checkStatus(@PathVariable Long productId) {
        return wishlistService.checkStatus(productId);
    }
}
