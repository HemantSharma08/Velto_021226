package com.solecraft.product.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.solecraft.product.dto.ProductResponse;
import com.solecraft.product.service.ProductService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/manager/products")
@RequiredArgsConstructor
public class ManagerProductController {

    private final ProductService productService;

    @GetMapping
    public List<ProductResponse> getProducts() {

        return productService.getActiveProducts();
    }

    @GetMapping("/{id}")
    public ProductResponse getProduct(@PathVariable Long id) {

        return productService.getActiveProductById(id);
    }
}