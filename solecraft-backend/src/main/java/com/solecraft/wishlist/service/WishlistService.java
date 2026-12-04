package com.solecraft.wishlist.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.common.util.SecurityUtils;
import com.solecraft.exception.BadRequestException;
import com.solecraft.exception.DuplicateResourceException;
import com.solecraft.exception.ResourceNotFoundException;
import com.solecraft.product.entity.Product;
import com.solecraft.product.entity.ProductStatus;
import com.solecraft.product.repository.ProductRepository;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;
import com.solecraft.wishlist.dto.WishlistItemResponse;
import com.solecraft.wishlist.dto.WishlistResponse;
import com.solecraft.wishlist.dto.WishlistStatusResponse;
import com.solecraft.wishlist.entity.Wishlist;
import com.solecraft.wishlist.entity.WishlistItem;
import com.solecraft.wishlist.mapper.WishlistMapper;
import com.solecraft.wishlist.repository.WishlistItemRepository;
import com.solecraft.wishlist.repository.WishlistRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final WishlistItemRepository wishlistItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final WishlistMapper wishlistMapper;

    public WishlistResponse getMyWishlist() {
        User user = getAuthenticatedCustomer();
        Wishlist wishlist = getOrCreateWishlist(user);
        return buildWishlistResponse(wishlist);
    }

    public WishlistResponse addProduct(Long productId) {
        User user = getAuthenticatedCustomer();
        Wishlist wishlist = getOrCreateWishlist(user);

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + productId));

        if (!ProductStatus.ACTIVE.name().equalsIgnoreCase(product.getStatus())
                || product.getCategory() == null
                || !product.getCategory().isActive()) {
            throw new BadRequestException("Product is not available to add to wishlist.");
        }

        if (wishlistItemRepository.existsByWishlistIdAndProductId(wishlist.getId(), productId)) {
            throw new DuplicateResourceException("Product is already in your wishlist.");
        }

        WishlistItem item = new WishlistItem();
        item.setProduct(product);
        wishlist.addItem(item);
        wishlistRepository.save(wishlist);

        Wishlist refreshed = wishlistRepository.findByUserId(user.getId()).orElse(wishlist);
        return buildWishlistResponse(refreshed);
    }

    public WishlistResponse removeProduct(Long productId) {
        User user = getAuthenticatedCustomer();
        Wishlist wishlist = getOrCreateWishlist(user);

        WishlistItem item = wishlistItemRepository.findByWishlistIdAndProductId(wishlist.getId(), productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found in your wishlist: " + productId));

        wishlist.removeItem(item);
        wishlistRepository.save(wishlist);

        Wishlist refreshed = wishlistRepository.findByUserId(user.getId()).orElse(wishlist);
        return buildWishlistResponse(refreshed);
    }

    @Transactional(readOnly = true)
    public WishlistStatusResponse checkStatus(Long productId) {
        User user = getAuthenticatedCustomer();
        boolean inWishlist = wishlistRepository.findByUserId(user.getId())
                .map(w -> wishlistItemRepository.existsByWishlistIdAndProductId(w.getId(), productId))
                .orElse(false);
        return new WishlistStatusResponse(productId, inWishlist);
    }

    private Wishlist getOrCreateWishlist(User user) {
        return wishlistRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    Wishlist wishlist = new Wishlist();
                    wishlist.setUser(user);
                    return wishlistRepository.save(wishlist);
                });
    }

    private WishlistResponse buildWishlistResponse(Wishlist wishlist) {
        List<WishlistItemResponse> items = wishlist.getItems()
                .stream()
                .map(wishlistMapper::toItemResponse)
                .toList();

        WishlistResponse response = new WishlistResponse();
        response.setId(wishlist.getId());
        response.setTotalItems(items.size());
        response.setItems(items);
        return response;
    }

    private User getAuthenticatedCustomer() {
        String email = SecurityUtils.getCurrentUserEmail();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated customer not found: " + email));
    }
}
