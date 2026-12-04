package com.solecraft.product.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.solecraft.category.entity.Category;
import com.solecraft.category.repository.CategoryRepository;
import com.solecraft.common.dto.PagedResponse;
import com.solecraft.exception.BadRequestException;
import com.solecraft.exception.DuplicateResourceException;
import com.solecraft.exception.ResourceNotFoundException;
import com.solecraft.product.dto.ProductImageRequest;
import com.solecraft.product.dto.ProductImageResponse;
import com.solecraft.product.dto.ProductRequest;
import com.solecraft.product.dto.ProductResponse;
import com.solecraft.product.dto.ProductSearchCriteria;
import com.solecraft.product.dto.ProductVariantRequest;
import com.solecraft.product.dto.ProductVariantResponse;
import com.solecraft.product.entity.Product;
import com.solecraft.product.entity.ProductImage;
import com.solecraft.product.entity.ProductStatus;
import com.solecraft.product.entity.ProductVariant;
import com.solecraft.product.mapper.ProductImageMapper;
import com.solecraft.product.mapper.ProductMapper;
import com.solecraft.product.mapper.ProductVariantMapper;
import com.solecraft.product.repository.ProductImageRepository;
import com.solecraft.product.repository.ProductRepository;
import com.solecraft.product.repository.ProductSpecification;
import com.solecraft.product.repository.ProductVariantRepository;
import com.solecraft.product.storage.ImageStorageService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "name", "price", "brand", "status", "featured", "createdAt", "updatedAt"
    );

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository imageRepository;
    private final CategoryRepository categoryRepository;
    private final ImageStorageService imageStorageService;

    private final ProductMapper productMapper;
    private final ProductVariantMapper variantMapper;
    private final ProductImageMapper imageMapper;

    // 1. CREATE PRODUCT
    public ProductResponse createProduct(ProductRequest request) {
        String normalizedSlug = normalizeSlug(request.getSlug());

        if (productRepository.existsBySlug(normalizedSlug)) {
            throw new DuplicateResourceException("Product slug already exists: " + normalizedSlug);
        }

        validateVariantRequestsWithinPayload(request.getVariants());
        for (ProductVariantRequest variantReq : request.getVariants()) {
            String sku = normalizeSku(variantReq.getSku());
            if (variantRepository.existsBySkuIgnoreCase(sku)) {
                throw new DuplicateResourceException("SKU already exists: " + sku);
            }
        }

        Category category = getActiveCategoryOrThrow(request.getCategoryId());

        Product product = productMapper.toEntity(request);
        product.setName(request.getName().trim());
        product.setSlug(normalizedSlug);
        product.setShortDescription(trimOrNull(request.getShortDescription()));
        product.setDescription(trimOrNull(request.getDescription()));
        product.setBrand(trimOrNull(request.getBrand()));
        product.setCategory(category);
        product.setStatus(ProductStatus.normalize(request.getStatus()));
        product.setFeatured(Boolean.TRUE.equals(request.getFeatured()));

        for (ProductVariantRequest variantRequest : request.getVariants()) {
            ProductVariant variant = variantMapper.toEntity(variantRequest);
            variant.setSku(normalizeSku(variantRequest.getSku()));
            variant.setSize(variantRequest.getSize().trim());
            variant.setColor(variantRequest.getColor().trim());
            product.addVariant(variant);
        }

        if (request.getImages() != null) {
            for (ProductImageRequest imageRequest : request.getImages()) {
                ProductImage image = imageMapper.toEntity(imageRequest);
                image.setImageUrl(imageRequest.getImageUrl().trim());
                image.setAltText(trimOrNull(imageRequest.getAltText()));
                product.addImage(image);
            }
            normalizePrimaryImage(product.getImages());
        }

        Product savedProduct = productRepository.save(product);
        return productMapper.toResponse(savedProduct);
    }

    // 2. SEARCH / LIST PRODUCTS - ADMIN
    @Transactional(readOnly = true)
    public PagedResponse<ProductResponse> searchAdminProducts(
            ProductSearchCriteria criteria,
            Pageable pageable) {

        ProductSearchCriteria effective = criteria != null ? criteria : new ProductSearchCriteria();
        validatePriceRange(effective.getMinPrice(), effective.getMaxPrice());

        Page<Product> page = productRepository.findAll(
                ProductSpecification.withCriteria(effective),
                sanitizePageable(pageable)
        );
        return PagedResponse.from(page.map(productMapper::toResponse));
    }

    // 3. SEARCH / LIST ACTIVE PRODUCTS - PUBLIC / CUSTOMER / MANAGER
    @Transactional(readOnly = true)
    public PagedResponse<ProductResponse> searchPublicProducts(
            ProductSearchCriteria criteria,
            Pageable pageable) {

        ProductSearchCriteria effective = criteria != null ? criteria : new ProductSearchCriteria();
        validatePriceRange(effective.getMinPrice(), effective.getMaxPrice());
        effective.setStatus(ProductStatus.ACTIVE.name());
        effective.setActiveCategoryOnly(true);

        Page<Product> page = productRepository.findAll(
                ProductSpecification.withCriteria(effective),
                sanitizePageable(pageable)
        );
        return PagedResponse.from(page.map(productMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getFeaturedProducts(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));
        ProductSearchCriteria criteria = new ProductSearchCriteria();
        criteria.setStatus(ProductStatus.ACTIVE.name());
        criteria.setActiveCategoryOnly(true);
        criteria.setFeatured(true);

        Pageable pageable = PageRequest.of(0, safeLimit, Sort.by(Sort.Direction.DESC, "createdAt"));
        return productRepository.findAll(ProductSpecification.withCriteria(criteria), pageable)
                .getContent()
                .stream()
                .map(productMapper::toResponse)
                .toList();
    }

    // 4. GET ALL PRODUCTS (non-paginated helper preserved)
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        return productRepository.findAll()
                .stream()
                .map(productMapper::toResponse)
                .toList();
    }

    // 5. GET ACTIVE PRODUCTS (non-paginated helper preserved)
    @Transactional(readOnly = true)
    public List<ProductResponse> getActiveProducts() {
        return productRepository.findByStatusIgnoreCase(ProductStatus.ACTIVE.name())
                .stream()
                .filter(p -> p.getCategory() != null && p.getCategory().isActive())
                .map(productMapper::toResponse)
                .toList();
    }

    // 6. GET PRODUCT BY ID - ADMIN
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = getProduct(id);
        return productMapper.toResponse(product);
    }

    // 7. GET ACTIVE PRODUCT BY ID - PUBLIC / CUSTOMER / MANAGER
    @Transactional(readOnly = true)
    public ProductResponse getActiveProductById(Long id) {
        Product product = getProduct(id);
        ensureActiveProductAndCategory(product);
        return productMapper.toResponse(product);
    }

    // 8. GET ACTIVE PRODUCT BY SLUG - PUBLIC
    @Transactional(readOnly = true)
    public ProductResponse getActiveProductBySlug(String slug) {
        String normalizedSlug = normalizeSlug(slug);
        Product product = productRepository.findBySlugAndStatusIgnoreCase(normalizedSlug, ProductStatus.ACTIVE.name())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with slug: " + normalizedSlug));
        ensureActiveProductAndCategory(product);
        return productMapper.toResponse(product);
    }

    // 9. GET PRODUCTS BY CATEGORY
    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsByCategory(Long categoryId) {
        Category category = categoryRepository.findByIdAndActiveTrue(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Active category not found with id: " + categoryId));

        return productRepository.findByCategoryIdAndStatusIgnoreCase(category.getId(), ProductStatus.ACTIVE.name())
                .stream()
                .map(productMapper::toResponse)
                .toList();
    }

    // 10. UPDATE PRODUCT (Non-destructive variant update + fixed SKU check)
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product existingProduct = getProduct(id);
        String normalizedSlug = normalizeSlug(request.getSlug());

        if (productRepository.existsBySlugAndIdNot(normalizedSlug, id)) {
            throw new DuplicateResourceException("Product slug already exists: " + normalizedSlug);
        }

        validateVariantRequestsWithinPayload(request.getVariants());

        Category category = getActiveCategoryOrThrow(request.getCategoryId());

        existingProduct.setName(request.getName().trim());
        existingProduct.setSlug(normalizedSlug);
        existingProduct.setShortDescription(trimOrNull(request.getShortDescription()));
        existingProduct.setDescription(trimOrNull(request.getDescription()));
        existingProduct.setPrice(request.getPrice());
        existingProduct.setBrand(trimOrNull(request.getBrand()));
        existingProduct.setCategory(category);
        if (request.getFeatured() != null) {
            existingProduct.setFeatured(request.getFeatured());
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            existingProduct.setStatus(ProductStatus.normalize(request.getStatus()));
        }

        reconcileVariants(existingProduct, request.getVariants());

        if (request.getImages() != null) {
            existingProduct.getImages().clear();
            for (ProductImageRequest imageRequest : request.getImages()) {
                ProductImage image = imageMapper.toEntity(imageRequest);
                image.setImageUrl(imageRequest.getImageUrl().trim());
                image.setAltText(trimOrNull(imageRequest.getAltText()));
                existingProduct.addImage(image);
            }
            normalizePrimaryImage(existingProduct.getImages());
        }

        Product updatedProduct = productRepository.save(existingProduct);
        return productMapper.toResponse(updatedProduct);
    }

    // 11. UPDATE PRODUCT STATUS (ACTIVE / INACTIVE / DRAFT)
    public ProductResponse updateProductStatus(Long id, String status) {
        Product product = getProduct(id);
        product.setStatus(ProductStatus.normalize(status));
        return productMapper.toResponse(productRepository.save(product));
    }

    // 12. DEACTIVATE PRODUCT (Safe soft delete)
    public void deactivateProduct(Long id) {
        Product product = getProduct(id);
        product.setStatus(ProductStatus.INACTIVE.name());
        productRepository.save(product);
    }

    // 13. VARIANT MANAGEMENT
    public ProductVariantResponse addVariant(Long productId, ProductVariantRequest request) {
        Product product = getProduct(productId);
        String sku = normalizeSku(request.getSku());
        String size = request.getSize().trim();
        String color = request.getColor().trim();

        if (variantRepository.existsBySkuIgnoreCase(sku)) {
            throw new DuplicateResourceException("SKU already exists: " + sku);
        }
        if (variantRepository.findByProductIdAndSizeIgnoreCaseAndColorIgnoreCase(productId, size, color).isPresent()) {
            throw new DuplicateResourceException(
                    "Variant already exists for size '" + size + "' and color '" + color + "'."
            );
        }

        ProductVariant variant = variantMapper.toEntity(request);
        variant.setSku(sku);
        variant.setSize(size);
        variant.setColor(color);
        product.addVariant(variant);

        ProductVariant saved = variantRepository.save(variant);
        return variantMapper.toResponse(saved);
    }

    public ProductVariantResponse updateVariant(Long variantId, ProductVariantRequest request) {
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Product variant not found with id: " + variantId));

        String sku = normalizeSku(request.getSku());
        String size = request.getSize().trim();
        String color = request.getColor().trim();

        if (variantRepository.existsBySkuIgnoreCaseAndIdNot(sku, variantId)) {
            throw new DuplicateResourceException("SKU already exists: " + sku);
        }

        variantRepository.findByProductIdAndSizeIgnoreCaseAndColorIgnoreCase(
                variant.getProduct().getId(), size, color
        ).ifPresent(other -> {
            if (!other.getId().equals(variantId)) {
                throw new DuplicateResourceException(
                        "Another variant already exists for size '" + size + "' and color '" + color + "'."
                );
            }
        });

        variant.setSku(sku);
        variant.setSize(size);
        variant.setColor(color);
        variant.setPrice(request.getPrice());
        if (request.getStockQuantity() != null) {
            variant.setStockQuantity(request.getStockQuantity());
        }
        if (request.getActive() != null) {
            variant.setActive(request.getActive());
        }

        return variantMapper.toResponse(variantRepository.save(variant));
    }

    public void deactivateVariant(Long variantId) {
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Product variant not found with id: " + variantId));

        long activeVariants = variant.getProduct().getVariants().stream()
                .filter(v -> v.isActive() && !v.getId().equals(variantId))
                .count();
        if (activeVariants == 0) {
            throw new BadRequestException("Cannot deactivate the last active variant of a product.");
        }

        variant.setActive(false);
        variantRepository.save(variant);
    }

    // 14. IMAGE MANAGEMENT
    public ProductImageResponse addImage(Long productId, ProductImageRequest request) {
        Product product = getProduct(productId);

        ProductImage image = imageMapper.toEntity(request);
        image.setImageUrl(request.getImageUrl().trim());
        image.setAltText(trimOrNull(request.getAltText()));
        if (image.getDisplayOrder() == null) {
            image.setDisplayOrder(product.getImages().size() + 1);
        }

        if (image.isPrimaryImage() || product.getImages().isEmpty()) {
            product.getImages().forEach(existing -> existing.setPrimaryImage(false));
            image.setPrimaryImage(true);
        }

        product.addImage(image);
        ProductImage saved = imageRepository.save(image);
        return imageMapper.toResponse(saved);
    }

    public ProductImageResponse uploadImage(
            Long productId,
            MultipartFile file,
            String altText,
            boolean primaryImage,
            Integer displayOrder) {

        Product product = getProduct(productId);
        String storedUrl = imageStorageService.store(file, "products");

        ProductImage image = new ProductImage();
        image.setImageUrl(storedUrl);
        image.setAltText(trimOrNull(altText));
        image.setDisplayOrder(displayOrder != null ? displayOrder : product.getImages().size() + 1);

        if (primaryImage || product.getImages().isEmpty()) {
            product.getImages().forEach(existing -> existing.setPrimaryImage(false));
            image.setPrimaryImage(true);
        } else {
            image.setPrimaryImage(false);
        }

        product.addImage(image);
        ProductImage saved = imageRepository.save(image);
        return imageMapper.toResponse(saved);
    }

    public ProductImageResponse setPrimaryImage(Long productId, Long imageId) {
        Product product = getProduct(productId);
        ProductImage target = imageRepository.findByIdAndProductId(imageId, productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product image not found with id: " + imageId + " for product: " + productId
                ));

        for (ProductImage img : product.getImages()) {
            img.setPrimaryImage(img.getId().equals(target.getId()));
        }
        productRepository.save(product);
        return imageMapper.toResponse(target);
    }

    public void deleteImage(Long productId, Long imageId) {
        Product product = getProduct(productId);
        ProductImage target = imageRepository.findByIdAndProductId(imageId, productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product image not found with id: " + imageId + " for product: " + productId
                ));

        boolean wasPrimary = target.isPrimaryImage();
        String imageUrl = target.getImageUrl();

        product.removeImage(target);
        if (wasPrimary && !product.getImages().isEmpty()) {
            product.getImages().get(0).setPrimaryImage(true);
        }

        productRepository.save(product);
        imageStorageService.delete(imageUrl);
    }

    // --- Helper methods ---

    private Product getProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    private Category getActiveCategoryOrThrow(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));
        if (!category.isActive()) {
            throw new BadRequestException("Cannot assign inactive category: " + category.getName());
        }
        return category;
    }

    private void ensureActiveProductAndCategory(Product product) {
        boolean categoryActive = product.getCategory() != null && product.getCategory().isActive();
        if (!ProductStatus.ACTIVE.name().equalsIgnoreCase(product.getStatus()) || !categoryActive) {
            throw new ResourceNotFoundException("Product is not available with id: " + product.getId());
        }
    }

    private void validateVariantRequestsWithinPayload(List<ProductVariantRequest> variants) {
        Set<String> seenSkus = new HashSet<>();
        Set<String> seenSizeColors = new HashSet<>();

        for (ProductVariantRequest variant : variants) {
            String sku = normalizeSku(variant.getSku()).toLowerCase();
            if (!seenSkus.add(sku)) {
                throw new DuplicateResourceException("Duplicate SKU in product request: " + variant.getSku().trim());
            }

            String combo = variant.getSize().trim().toLowerCase() + "|" + variant.getColor().trim().toLowerCase();
            if (!seenSizeColors.add(combo)) {
                throw new BadRequestException(
                        "Duplicate size and color combination in request: "
                                + variant.getSize().trim() + " / " + variant.getColor().trim()
                );
            }
        }
    }

    private void reconcileVariants(Product existingProduct, List<ProductVariantRequest> requests) {
        Map<Long, ProductVariant> byId = new HashMap<>();
        Map<String, ProductVariant> bySizeColor = new HashMap<>();
        for (ProductVariant existing : existingProduct.getVariants()) {
            if (existing.getId() != null) {
                byId.put(existing.getId(), existing);
            }
            bySizeColor.put(sizeColorKey(existing.getSize(), existing.getColor()), existing);
        }

        Set<Long> retainedIds = new HashSet<>();
        List<ProductVariant> newlyAdded = new ArrayList<>();

        for (ProductVariantRequest req : requests) {
            String sku = normalizeSku(req.getSku());
            String size = req.getSize().trim();
            String color = req.getColor().trim();

            ProductVariant target = null;
            if (req.getId() != null) {
                target = byId.get(req.getId());
                if (target == null) {
                    throw new ResourceNotFoundException(
                            "Variant id " + req.getId() + " does not belong to product " + existingProduct.getId()
                    );
                }
            } else {
                target = bySizeColor.get(sizeColorKey(size, color));
            }

            if (target != null) {
                if (variantRepository.existsBySkuIgnoreCaseAndIdNot(sku, target.getId())) {
                    throw new DuplicateResourceException("SKU already exists: " + sku);
                }
                target.setSku(sku);
                target.setSize(size);
                target.setColor(color);
                target.setPrice(req.getPrice());
                if (req.getStockQuantity() != null) {
                    target.setStockQuantity(req.getStockQuantity());
                }
                if (req.getActive() != null) {
                    target.setActive(req.getActive());
                }
                retainedIds.add(target.getId());
            } else {
                if (variantRepository.existsBySkuIgnoreCase(sku)) {
                    throw new DuplicateResourceException("SKU already exists: " + sku);
                }
                ProductVariant created = variantMapper.toEntity(req);
                created.setSku(sku);
                created.setSize(size);
                created.setColor(color);
                newlyAdded.add(created);
            }
        }

        existingProduct.getVariants().removeIf(
                v -> v.getId() != null && !retainedIds.contains(v.getId())
        );
        for (ProductVariant created : newlyAdded) {
            existingProduct.addVariant(created);
        }
    }

    private void normalizePrimaryImage(List<ProductImage> images) {
        if (images == null || images.isEmpty()) {
            return;
        }
        boolean foundPrimary = false;
        for (ProductImage img : images) {
            if (img.isPrimaryImage() && !foundPrimary) {
                foundPrimary = true;
            } else {
                img.setPrimaryImage(false);
            }
        }
        if (!foundPrimary) {
            images.get(0).setPrimaryImage(true);
        }
    }

    private Pageable sanitizePageable(Pageable pageable) {
        if (pageable == null) {
            return PageRequest.of(0, 12, Sort.by(Sort.Direction.DESC, "createdAt"));
        }
        int page = Math.max(0, pageable.getPageNumber());
        int size = pageable.getPageSize() <= 0 ? 12 : Math.min(pageable.getPageSize(), 100);

        List<Sort.Order> safeOrders = new ArrayList<>();
        for (Sort.Order order : pageable.getSort()) {
            if (ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
                safeOrders.add(order);
            }
        }
        Sort sort = safeOrders.isEmpty()
                ? Sort.by(Sort.Direction.DESC, "createdAt")
                : Sort.by(safeOrders);

        return PageRequest.of(page, size, sort);
    }

    private void validatePriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BadRequestException("minPrice cannot be greater than maxPrice.");
        }
    }

    private String normalizeSlug(String slug) {
        if (slug == null || slug.isBlank()) {
            throw new BadRequestException("Product slug is required.");
        }
        return slug.trim().toLowerCase();
    }

    private String normalizeSku(String sku) {
        if (sku == null || sku.isBlank()) {
            throw new BadRequestException("Variant SKU is required.");
        }
        return sku.trim();
    }

    private String sizeColorKey(String size, String color) {
        return size.trim().toLowerCase() + "|" + color.trim().toLowerCase();
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
