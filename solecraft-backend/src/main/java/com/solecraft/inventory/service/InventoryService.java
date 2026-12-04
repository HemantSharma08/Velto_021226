package com.solecraft.inventory.service;

import java.math.BigDecimal;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.common.dto.PagedResponse;
import com.solecraft.common.util.SecurityUtils;
import com.solecraft.event.LowStockEvent;
import com.solecraft.exception.BadRequestException;
import com.solecraft.exception.InsufficientStockException;
import com.solecraft.exception.ResourceNotFoundException;
import com.solecraft.inventory.dto.InventoryAdjustmentOperation;
import com.solecraft.inventory.dto.InventoryAdjustmentRequest;
import com.solecraft.inventory.dto.InventoryItemResponse;
import com.solecraft.inventory.dto.InventoryStockChangeRequest;
import com.solecraft.inventory.dto.InventorySummaryResponse;
import com.solecraft.inventory.dto.InventoryTransactionResponse;
import com.solecraft.inventory.entity.InventoryStockStatus;
import com.solecraft.inventory.entity.InventoryTransaction;
import com.solecraft.inventory.entity.StockMovementType;
import com.solecraft.inventory.mapper.InventoryMapper;
import com.solecraft.inventory.repository.InventorySpecification;
import com.solecraft.inventory.repository.InventoryTransactionRepository;
import com.solecraft.inventory.repository.InventoryTransactionSpecification;
import com.solecraft.product.entity.ProductStatus;
import com.solecraft.product.entity.ProductVariant;
import com.solecraft.product.repository.ProductVariantRepository;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class InventoryService {

    private static final Set<String> ALLOWED_INVENTORY_SORTS = Set.of(
            "id", "sku", "size", "color", "stockQuantity", "price", "active"
    );

    private static final Set<String> ALLOWED_TX_SORTS = Set.of(
            "id", "createdAt", "previousQuantity", "quantityChanged", "newQuantity", "transactionType"
    );

    private final ProductVariantRepository variantRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final InventoryMapper inventoryMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.inventory.low-stock-threshold:5}")
    private int defaultLowStockThreshold;

    @Transactional(readOnly = true)
    public PagedResponse<InventoryItemResponse> getInventory(
            String keyword,
            Long categoryId,
            String brand,
            String shoeSize,
            Boolean activeOnly,
            InventoryStockStatus stockStatus,
            Pageable pageable) {

        Page<ProductVariant> page = variantRepository.findAll(
                InventorySpecification.withFilters(
                        keyword,
                        categoryId,
                        brand,
                        shoeSize,
                        activeOnly,
                        stockStatus,
                        defaultLowStockThreshold
                ),
                sanitizePageable(pageable, ALLOWED_INVENTORY_SORTS, "id")
        );

        return PagedResponse.from(
                page.map(v -> inventoryMapper.toItemResponse(v, defaultLowStockThreshold))
        );
    }

    @Transactional(readOnly = true)
    public PagedResponse<InventoryItemResponse> getLowStockItems(
            Integer customThreshold,
            Pageable pageable) {

        int threshold = customThreshold != null ? customThreshold : defaultLowStockThreshold;
        if (threshold < 0) {
            throw new BadRequestException("Low-stock threshold cannot be negative.");
        }

        Page<ProductVariant> page = variantRepository.findAll(
                InventorySpecification.withFilters(
                        null, null, null, null, true, InventoryStockStatus.LOW_STOCK, threshold
                ),
                sanitizePageable(pageable, ALLOWED_INVENTORY_SORTS, "stockQuantity")
        );

        return PagedResponse.from(
                page.map(v -> inventoryMapper.toItemResponse(v, threshold))
        );
    }

    @Transactional(readOnly = true)
    public PagedResponse<InventoryItemResponse> getOutOfStockItems(Pageable pageable) {
        Page<ProductVariant> page = variantRepository.findAll(
                InventorySpecification.withFilters(
                        null, null, null, null, true, InventoryStockStatus.OUT_OF_STOCK, defaultLowStockThreshold
                ),
                sanitizePageable(pageable, ALLOWED_INVENTORY_SORTS, "id")
        );

        return PagedResponse.from(
                page.map(v -> inventoryMapper.toItemResponse(v, defaultLowStockThreshold))
        );
    }

    @Transactional(readOnly = true)
    public InventoryItemResponse getBySku(String sku) {
        if (sku == null || sku.isBlank()) {
            throw new BadRequestException("SKU is required.");
        }
        ProductVariant variant = variantRepository.findBySkuIgnoreCase(sku.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Product variant not found with SKU: " + sku.trim()));

        return inventoryMapper.toItemResponse(variant, defaultLowStockThreshold);
    }

    @Transactional(readOnly = true)
    public InventorySummaryResponse getSummary() {
        InventorySummaryResponse summary = new InventorySummaryResponse();
        summary.setTotalVariants(variantRepository.count());
        summary.setActiveVariants(variantRepository.countByActiveTrue());
        summary.setOutOfStockCount(variantRepository.countByActiveTrueAndStockQuantity(0));
        summary.setLowStockCount(
                defaultLowStockThreshold >= 1
                        ? variantRepository.countByActiveTrueAndStockQuantityBetween(1, defaultLowStockThreshold)
                        : 0L
        );
        summary.setInStockCount(
                variantRepository.countByActiveTrueAndStockQuantityGreaterThan(defaultLowStockThreshold)
        );
        summary.setTotalUnits(variantRepository.sumActiveStockQuantity());
        BigDecimal value = variantRepository.calculateActiveInventoryValue();
        summary.setTotalInventoryValue(value != null ? value : BigDecimal.ZERO);
        summary.setLowStockThreshold(defaultLowStockThreshold);
        return summary;
    }

    @Transactional(readOnly = true)
    public PagedResponse<InventoryTransactionResponse> getTransactions(
            Long variantId,
            Long productId,
            String sku,
            StockMovementType transactionType,
            Pageable pageable) {

        Page<InventoryTransaction> page = transactionRepository.findAll(
                InventoryTransactionSpecification.withFilters(variantId, productId, sku, transactionType),
                sanitizePageable(pageable, ALLOWED_TX_SORTS, "createdAt")
        );

        return PagedResponse.from(page.map(inventoryMapper::toTransactionResponse));
    }

    public InventoryTransactionResponse addStock(InventoryStockChangeRequest request) {
        ProductVariant variant = lockVariant(request.getVariantId(), request.getSku());
        User actor = getAuthenticatedUser();

        int previousQty = safeQty(variant.getStockQuantity());
        int delta = request.getQuantity();
        int newQty = previousQty + delta;

        variant.setStockQuantity(newQty);
        variantRepository.save(variant);

        InventoryTransaction tx = recordTransaction(
                variant, previousQty, delta, newQty, StockMovementType.STOCK_IN,
                request.getReason().trim(), null, actor
        );
        return inventoryMapper.toTransactionResponse(tx);
    }

    public InventoryTransactionResponse reduceStock(InventoryStockChangeRequest request) {
        ProductVariant variant = lockVariant(request.getVariantId(), request.getSku());
        User actor = getAuthenticatedUser();

        int previousQty = safeQty(variant.getStockQuantity());
        int reduction = request.getQuantity();
        if (previousQty < reduction) {
            throw new InsufficientStockException(
                    "Insufficient stock for SKU '" + variant.getSku()
                            + "'. Available: " + previousQty + ", requested reduction: " + reduction
            );
        }

        int newQty = previousQty - reduction;
        variant.setStockQuantity(newQty);
        variantRepository.save(variant);

        InventoryTransaction tx = recordTransaction(
                variant, previousQty, -reduction, newQty, StockMovementType.STOCK_OUT,
                request.getReason().trim(), null, actor
        );

        publishLowStockIfNeeded(variant, newQty);
        return inventoryMapper.toTransactionResponse(tx);
    }

    public InventoryTransactionResponse adjustStock(InventoryAdjustmentRequest request) {
        ProductVariant variant = lockVariant(request.getVariantId(), request.getSku());
        User actor = getAuthenticatedUser();

        int previousQty = safeQty(variant.getStockQuantity());
        int requestedQty = request.getQuantity();

        int newQty;
        StockMovementType movementType;

        switch (request.getOperation()) {
            case ADD -> {
                if (requestedQty <= 0) {
                    throw new BadRequestException("Quantity must be at least 1 for ADD operation.");
                }
                newQty = previousQty + requestedQty;
                movementType = StockMovementType.STOCK_IN;
            }
            case REDUCE -> {
                if (requestedQty <= 0) {
                    throw new BadRequestException("Quantity must be at least 1 for REDUCE operation.");
                }
                if (previousQty < requestedQty) {
                    throw new InsufficientStockException(
                            "Insufficient stock for SKU '" + variant.getSku()
                                    + "'. Available: " + previousQty + ", requested reduction: " + requestedQty
                    );
                }
                newQty = previousQty - requestedQty;
                movementType = StockMovementType.STOCK_OUT;
            }
            case SET -> {
                if (requestedQty == previousQty) {
                    throw new BadRequestException("Stock quantity for SKU '" + variant.getSku()
                            + "' is already " + previousQty + ".");
                }
                newQty = requestedQty;
                movementType = StockMovementType.ADJUSTMENT;
            }
            default -> throw new BadRequestException("Unsupported adjustment operation.");
        }

        int delta = newQty - previousQty;
        variant.setStockQuantity(newQty);
        variantRepository.save(variant);

        InventoryTransaction tx = recordTransaction(
                variant, previousQty, delta, newQty, movementType,
                request.getReason().trim(), null, actor
        );

        if (delta < 0) {
            publishLowStockIfNeeded(variant, newQty);
        }

        return inventoryMapper.toTransactionResponse(tx);
    }

    /**
     * Thread-safe stock deduction for order placement using PESSIMISTIC_WRITE lock.
     */
    public void reserveStockForOrder(
            Long variantId,
            int quantity,
            String orderNumber,
            User performedBy) {

        if (quantity <= 0) {
            throw new BadRequestException("Order quantity must be positive.");
        }

        ProductVariant variant = variantRepository.findByIdForUpdate(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Product variant not found with id: " + variantId));

        if (!variant.isActive()
                || variant.getProduct() == null
                || !ProductStatus.ACTIVE.name().equalsIgnoreCase(variant.getProduct().getStatus())) {
            throw new BadRequestException("Product variant '" + variant.getSku() + "' is not active for purchase.");
        }

        int previousQty = safeQty(variant.getStockQuantity());
        if (previousQty < quantity) {
            throw new InsufficientStockException(
                    "Insufficient stock for '" + variant.getProduct().getName()
                            + "' (" + variant.getSize() + "/" + variant.getColor()
                            + "). Available: " + previousQty + ", requested: " + quantity
            );
        }

        int newQty = previousQty - quantity;
        variant.setStockQuantity(newQty);
        variantRepository.save(variant);

        recordTransaction(
                variant, previousQty, -quantity, newQty, StockMovementType.ORDER_RESERVATION,
                "Stock reserved for order " + orderNumber, orderNumber, performedBy
        );

        publishLowStockIfNeeded(variant, newQty);
    }

    /**
     * Thread-safe stock restoration for cancelled/returned orders.
     */
    public void restoreStockForOrder(
            Long variantId,
            int quantity,
            String orderNumber,
            User performedBy,
            String reason) {

        if (quantity <= 0) {
            return;
        }

        ProductVariant variant = variantRepository.findByIdForUpdate(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Product variant not found with id: " + variantId));

        int previousQty = safeQty(variant.getStockQuantity());
        int newQty = previousQty + quantity;
        variant.setStockQuantity(newQty);
        variantRepository.save(variant);

        recordTransaction(
                variant, previousQty, quantity, newQty, StockMovementType.ORDER_RESTORE,
                reason != null ? reason : "Stock restored for order " + orderNumber,
                orderNumber, performedBy
        );
    }

    // --- Helpers ---

    private ProductVariant lockVariant(Long variantId, String sku) {
        if (variantId != null) {
            return variantRepository.findByIdForUpdate(variantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product variant not found with id: " + variantId));
        }
        if (sku != null && !sku.isBlank()) {
            return variantRepository.findBySkuIgnoreCaseForUpdate(sku.trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Product variant not found with SKU: " + sku.trim()));
        }
        throw new BadRequestException("Either variantId or sku must be provided.");
    }

    private InventoryTransaction recordTransaction(
            ProductVariant variant,
            int previousQty,
            int delta,
            int newQty,
            StockMovementType type,
            String reason,
            String referenceOrderNumber,
            User performedBy) {

        InventoryTransaction tx = new InventoryTransaction();
        tx.setProductVariant(variant);
        tx.setPreviousQuantity(previousQty);
        tx.setQuantityChanged(delta);
        tx.setNewQuantity(newQty);
        tx.setTransactionType(type);
        tx.setReason(reason);
        tx.setReferenceOrderNumber(referenceOrderNumber);
        tx.setPerformedBy(performedBy);
        return transactionRepository.save(tx);
    }

    private void publishLowStockIfNeeded(ProductVariant variant, int currentStock) {
        if (currentStock <= defaultLowStockThreshold && variant.getProduct() != null) {
            eventPublisher.publishEvent(new LowStockEvent(
                    variant.getId(),
                    variant.getProduct().getId(),
                    variant.getProduct().getName(),
                    variant.getSku(),
                    variant.getSize(),
                    variant.getColor(),
                    currentStock,
                    defaultLowStockThreshold
            ));
        }
    }

    private User getAuthenticatedUser() {
        String email = SecurityUtils.getCurrentUserEmail();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found: " + email));
    }

    private int safeQty(Integer qty) {
        return qty != null ? qty : 0;
    }

    private Pageable sanitizePageable(Pageable pageable, Set<String> allowedFields, String defaultField) {
        if (pageable == null) {
            return PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, defaultField));
        }
        int page = Math.max(0, pageable.getPageNumber());
        int size = pageable.getPageSize() <= 0 ? 20 : Math.min(pageable.getPageSize(), 100);

        var safeOrders = pageable.getSort().stream()
                .filter(order -> allowedFields.contains(order.getProperty()))
                .toList();

        Sort sort = safeOrders.isEmpty()
                ? Sort.by(Sort.Direction.DESC, defaultField)
                : Sort.by(safeOrders);

        return PageRequest.of(page, size, sort);
    }
}
