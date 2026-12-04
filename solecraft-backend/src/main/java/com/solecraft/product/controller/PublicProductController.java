package com.solecraft.product.controller;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import com.solecraft.common.dto.PagedResponse;
import com.solecraft.product.dto.ProductResponse;
import com.solecraft.product.dto.ProductSearchCriteria;
import com.solecraft.product.service.ProductService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class PublicProductController {

    private final ProductService productService;

    @GetMapping
    public PagedResponse<ProductResponse> browseProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(name = "shoeSize", required = false) String shoeSize,
            @RequestParam(required = false) String color,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) Boolean featured,
            @RequestParam(required = false) Boolean inStockOnly,
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        ProductSearchCriteria criteria = new ProductSearchCriteria();
        criteria.setKeyword(keyword);
        criteria.setCategoryId(categoryId);
        criteria.setMinPrice(minPrice);
        criteria.setMaxPrice(maxPrice);
        criteria.setSize(shoeSize);
        criteria.setColor(color);
        criteria.setBrand(brand);
        criteria.setFeatured(featured);
        criteria.setInStockOnly(inStockOnly);

        return productService.searchPublicProducts(criteria, pageable);
    }

    @GetMapping("/featured")
    public List<ProductResponse> getFeaturedProducts(
            @RequestParam(defaultValue = "8") int limit) {

        return productService.getFeaturedProducts(limit);
    }

    @GetMapping("/{id}")
    public ProductResponse getProductById(@PathVariable Long id) {
        return productService.getActiveProductById(id);
    }

    @GetMapping("/slug/{slug}")
    public ProductResponse getProductBySlug(@PathVariable String slug) {
        return productService.getActiveProductBySlug(slug);
    }
}
