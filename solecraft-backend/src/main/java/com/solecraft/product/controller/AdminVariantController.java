package com.solecraft.product.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.solecraft.product.dto.ProductVariantRequest;
import com.solecraft.product.dto.ProductVariantResponse;
import com.solecraft.product.service.ProductService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminVariantController {

    private final ProductService productService;

    @PostMapping("/products/{productId}/variants")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductVariantResponse addVariant(
            @PathVariable Long productId,
            @Valid @RequestBody ProductVariantRequest request) {

        return productService.addVariant(productId, request);
    }

    @PutMapping("/variants/{variantId}")
    public ProductVariantResponse updateVariant(
            @PathVariable Long variantId,
            @Valid @RequestBody ProductVariantRequest request) {

        return productService.updateVariant(variantId, request);
    }

    @DeleteMapping("/variants/{variantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateVariant(@PathVariable Long variantId) {

        productService.deactivateVariant(variantId);
    }
}
