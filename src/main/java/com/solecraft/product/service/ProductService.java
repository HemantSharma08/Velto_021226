package com.solecraft.product.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.category.entity.Category;
import com.solecraft.category.repository.CategoryRepository;

import com.solecraft.product.dto.ProductRequest;
import com.solecraft.product.dto.ProductResponse;
import com.solecraft.product.entity.Product;
import com.solecraft.product.entity.ProductVariant;
import com.solecraft.product.entity.ProductImage;

import com.solecraft.product.mapper.ProductMapper;
import com.solecraft.product.mapper.ProductVariantMapper;
import com.solecraft.product.mapper.ProductImageMapper;

import com.solecraft.product.repository.ProductRepository;
import com.solecraft.product.repository.ProductVariantRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final CategoryRepository categoryRepository;

    private final ProductMapper productMapper;
    private final ProductVariantMapper variantMapper;
    private final ProductImageMapper imageMapper;

    // 1. CREATE PRODUCT
    public ProductResponse createProduct(ProductRequest request) {

        if (productRepository.existsBySlug(request.getSlug().trim())) {
            throw new IllegalArgumentException(
                "Product slug already exists"
            );
        }

        validateVariantSkus(request);

        Category category = categoryRepository
                .findById(request.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException(
                    "Category not found"
                ));

        if (!category.isActive()) {
            throw new IllegalArgumentException(
                "Cannot create product in inactive category"
            );
        }

        Product product = productMapper.toEntity(request);

        product.setName(request.getName().trim());
        product.setSlug(request.getSlug().trim().toLowerCase());
        product.setCategory(category);
        product.setStatus("ACTIVE");

        // Add variants
        for (var variantRequest : request.getVariants()) {

            ProductVariant variant =
                    variantMapper.toEntity(variantRequest);

            product.addVariant(variant);
        }

        // Add images
        if (request.getImages() != null) {

            for (var imageRequest : request.getImages()) {

                ProductImage image =
                        imageMapper.toEntity(imageRequest);

                product.addImage(image);
            }
        }

        Product savedProduct = productRepository.save(product);

        return productMapper.toResponse(savedProduct);
    }

    // 2. GET ALL PRODUCTS - ADMIN
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {

        return productRepository.findAll()
                .stream()
                .map(productMapper::toResponse)
                .toList();
    }

    // 3. GET ACTIVE PRODUCTS - MANAGER/CUSTOMER
    @Transactional(readOnly = true)
    public List<ProductResponse> getActiveProducts() {

        return productRepository
                .findByStatusIgnoreCase("ACTIVE")
                .stream()
                .map(productMapper::toResponse)
                .toList();
    }

    // 4. GET PRODUCT BY ID
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {

        Product product = getProduct(id);

        return productMapper.toResponse(product);
    }

    // 5. GET ACTIVE PRODUCT BY ID
    @Transactional(readOnly = true)
    public ProductResponse getActiveProductById(Long id) {

        Product product = getProduct(id);

        if (!"ACTIVE".equalsIgnoreCase(product.getStatus())) {
            throw new IllegalArgumentException(
                "Product is not available"
            );
        }

        return productMapper.toResponse(product);
    }

    // 6. GET PRODUCTS BY CATEGORY
    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsByCategory(
            Long categoryId) {

        return productRepository
                .findByCategoryIdAndStatusIgnoreCase(
                    categoryId,
                    "ACTIVE"
                )
                .stream()
                .map(productMapper::toResponse)
                .toList();
    }

    // 7. UPDATE PRODUCT
    public ProductResponse updateProduct(
            Long id,
            ProductRequest request) {

        Product existingProduct = getProduct(id);

        if (productRepository.existsBySlugAndIdNot(
                request.getSlug().trim().toLowerCase(), id)) {

            throw new IllegalArgumentException(
                "Product slug already exists"
            );
        }

        validateVariantSkus(request);

        Category category = categoryRepository
                .findById(request.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException(
                    "Category not found"
                ));

        if (!category.isActive()) {
            throw new IllegalArgumentException(
                "Cannot assign inactive category"
            );
        }

        // Update basic product fields
        existingProduct.setName(request.getName().trim());
        existingProduct.setSlug(
            request.getSlug().trim().toLowerCase()
        );
        existingProduct.setDescription(request.getDescription());
        existingProduct.setPrice(request.getPrice());
        existingProduct.setBrand(request.getBrand());
        existingProduct.setCategory(category);

        // Replace dependent variants and images
        existingProduct.getVariants().clear();
        existingProduct.getImages().clear();

        for (var variantRequest : request.getVariants()) {

            ProductVariant variant =
                    variantMapper.toEntity(variantRequest);

            existingProduct.addVariant(variant);
        }

        if (request.getImages() != null) {

            for (var imageRequest : request.getImages()) {

                ProductImage image =
                        imageMapper.toEntity(imageRequest);

                existingProduct.addImage(image);
            }
        }

        Product updatedProduct =
                productRepository.save(existingProduct);

        return productMapper.toResponse(updatedProduct);
    }

    // 8. DEACTIVATE PRODUCT
    public void deactivateProduct(Long id) {

        Product product = getProduct(id);

        product.setStatus("INACTIVE");

        productRepository.save(product);
    }

    private Product getProduct(Long id) {

        return productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                    "Product not found with id: " + id
                ));
    }

    private void validateVariantSkus(ProductRequest request) {

        var skus = request.getVariants()
                .stream()
                .map(v -> v.getSku().trim())
                .toList();

        if (skus.stream().distinct().count() != skus.size()) {
            throw new IllegalArgumentException(
                "Duplicate SKU in product request"
            );
        }

        for (String sku : skus) {

            boolean exists = variantRepository.existsBySku(sku);

            if (exists) {
                throw new IllegalArgumentException(
                    "SKU already exists: " + sku
                );
            }
        }
    }
}