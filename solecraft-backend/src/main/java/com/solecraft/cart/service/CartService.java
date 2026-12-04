package com.solecraft.cart.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.cart.dto.AddToCartRequest;
import com.solecraft.cart.dto.CartItemResponse;
import com.solecraft.cart.dto.CartResponse;
import com.solecraft.cart.dto.UpdateCartItemRequest;
import com.solecraft.cart.entity.Cart;
import com.solecraft.cart.entity.CartItem;
import com.solecraft.cart.mapper.CartMapper;
import com.solecraft.cart.repository.CartItemRepository;
import com.solecraft.cart.repository.CartRepository;
import com.solecraft.common.util.SecurityUtils;
import com.solecraft.exception.BadRequestException;
import com.solecraft.exception.InsufficientStockException;
import com.solecraft.exception.ResourceNotFoundException;
import com.solecraft.product.entity.Product;
import com.solecraft.product.entity.ProductStatus;
import com.solecraft.product.entity.ProductVariant;
import com.solecraft.product.repository.ProductVariantRepository;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductVariantRepository variantRepository;
    private final UserRepository userRepository;
    private final CartMapper cartMapper;

    @Value("${app.order.free-shipping-threshold:2999.00}")
    private BigDecimal freeShippingThreshold;

    @Value("${app.order.shipping-fee:149.00}")
    private BigDecimal standardShippingFee;

    public CartResponse getMyCart() {
        User user = getAuthenticatedCustomer();
        Cart cart = getOrCreateCart(user);
        return buildCartResponse(cart);
    }

    public CartResponse addItem(AddToCartRequest request) {
        User user = getAuthenticatedCustomer();
        Cart cart = getOrCreateCart(user);

        ProductVariant variant = variantRepository.findById(request.getVariantId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product variant not found with id: " + request.getVariantId()
                ));

        validateVariantPurchasable(variant);

        CartItem existingItem = cartItemRepository
                .findByCartIdAndProductVariantId(cart.getId(), variant.getId())
                .orElse(null);

        int existingQty = existingItem != null ? existingItem.getQuantity() : 0;
        int requestedTotalQty = existingQty + request.getQuantity();

        if (requestedTotalQty > 20) {
            throw new BadRequestException("Maximum 20 units per variant allowed in cart.");
        }

        validateStock(variant, requestedTotalQty);

        if (existingItem != null) {
            existingItem.setQuantity(requestedTotalQty);
            cartItemRepository.save(existingItem);
        } else {
            CartItem item = new CartItem();
            item.setProductVariant(variant);
            item.setQuantity(request.getQuantity());
            cart.addItem(item);
            cartRepository.save(cart);
        }

        Cart refreshed = cartRepository.findByUserId(user.getId()).orElse(cart);
        return buildCartResponse(refreshed);
    }

    public CartResponse updateItemQuantity(Long itemId, UpdateCartItemRequest request) {
        User user = getAuthenticatedCustomer();
        CartItem item = getOwnedCartItem(itemId, user.getId());

        ProductVariant variant = item.getProductVariant();
        validateVariantPurchasable(variant);
        validateStock(variant, request.getQuantity());

        item.setQuantity(request.getQuantity());
        cartItemRepository.save(item);

        Cart refreshed = cartRepository.findByUserId(user.getId()).orElse(item.getCart());
        return buildCartResponse(refreshed);
    }

    public CartResponse removeItem(Long itemId) {
        User user = getAuthenticatedCustomer();
        CartItem item = getOwnedCartItem(itemId, user.getId());
        Cart cart = item.getCart();

        cart.removeItem(item);
        cartRepository.save(cart);

        Cart refreshed = cartRepository.findByUserId(user.getId()).orElse(cart);
        return buildCartResponse(refreshed);
    }

    public void clearMyCart() {
        User user = getAuthenticatedCustomer();
        cartRepository.findByUserId(user.getId()).ifPresent(cart -> {
            cart.getItems().clear();
            cartRepository.save(cart);
        });
    }

    // --- Helpers ---

    private Cart getOrCreateCart(User user) {
        return cartRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    Cart cart = new Cart();
                    cart.setUser(user);
                    return cartRepository.save(cart);
                });
    }

    private CartItem getOwnedCartItem(Long itemId, Long userId) {
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found with id: " + itemId));

        if (!item.getCart().getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You do not have permission to modify another customer's cart.");
        }
        return item;
    }

    private void validateVariantPurchasable(ProductVariant variant) {
        if (!variant.isActive()) {
            throw new BadRequestException("Selected product variant '" + variant.getSku() + "' is unavailable.");
        }
        Product product = variant.getProduct();
        if (product == null
                || !ProductStatus.ACTIVE.name().equalsIgnoreCase(product.getStatus())
                || product.getCategory() == null
                || !product.getCategory().isActive()) {
            throw new BadRequestException("Selected product is currently unavailable.");
        }
    }

    private void validateStock(ProductVariant variant, int desiredQuantity) {
        int available = variant.getStockQuantity() != null ? variant.getStockQuantity() : 0;
        if (available <= 0) {
            throw new InsufficientStockException(
                    "Variant '" + variant.getSku() + "' (" + variant.getSize() + "/" + variant.getColor()
                            + ") is out of stock."
            );
        }
        if (desiredQuantity > available) {
            throw new InsufficientStockException(
                    "Only " + available + " units available for SKU '" + variant.getSku()
                            + "', requested " + desiredQuantity + "."
            );
        }
    }

    private CartResponse buildCartResponse(Cart cart) {
        List<CartItemResponse> itemResponses = cart.getItems()
                .stream()
                .map(cartMapper::toItemResponse)
                .toList();

        int totalItems = itemResponses.size();
        int totalQuantity = itemResponses.stream()
                .mapToInt(i -> i.getQuantity() != null ? i.getQuantity() : 0)
                .sum();

        BigDecimal subtotal = itemResponses.stream()
                .map(CartItemResponse::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal shipping = BigDecimal.ZERO;
        if (totalQuantity > 0 && subtotal.compareTo(freeShippingThreshold) < 0) {
            shipping = standardShippingFee;
        }

        CartResponse response = new CartResponse();
        response.setId(cart.getId());
        response.setTotalItems(totalItems);
        response.setTotalQuantity(totalQuantity);
        response.setSubtotal(subtotal);
        response.setEstimatedShipping(shipping);
        response.setTotal(subtotal.add(shipping));
        response.setItems(itemResponses);
        return response;
    }

    private User getAuthenticatedCustomer() {
        String email = SecurityUtils.getCurrentUserEmail();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated customer not found: " + email));
    }
}
