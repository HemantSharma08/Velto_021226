package com.solecraft.inventory.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.solecraft.common.dto.PagedResponse;
import com.solecraft.inventory.dto.InventoryAdjustmentRequest;
import com.solecraft.inventory.dto.InventoryItemResponse;
import com.solecraft.inventory.dto.InventoryStockChangeRequest;
import com.solecraft.inventory.dto.InventorySummaryResponse;
import com.solecraft.inventory.dto.InventoryTransactionResponse;
import com.solecraft.inventory.entity.InventoryStockStatus;
import com.solecraft.inventory.entity.StockMovementType;
import com.solecraft.inventory.service.InventoryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER', 'MANAGER')")
    public PagedResponse<InventoryItemResponse> getInventory(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String brand,
            @RequestParam(name = "shoeSize", required = false) String shoeSize,
            @RequestParam(required = false) Boolean activeOnly,
            @RequestParam(required = false) InventoryStockStatus stockStatus,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {

        return inventoryService.getInventory(
                keyword, categoryId, brand, shoeSize, activeOnly, stockStatus, pageable
        );
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER', 'MANAGER')")
    public InventorySummaryResponse getSummary() {
        return inventoryService.getSummary();
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER', 'MANAGER')")
    public PagedResponse<InventoryItemResponse> getLowStockItems(
            @RequestParam(required = false) Integer threshold,
            @PageableDefault(size = 20, sort = "stockQuantity", direction = Sort.Direction.ASC) Pageable pageable) {

        return inventoryService.getLowStockItems(threshold, pageable);
    }

    @GetMapping("/out-of-stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER', 'MANAGER')")
    public PagedResponse<InventoryItemResponse> getOutOfStockItems(
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {

        return inventoryService.getOutOfStockItems(pageable);
    }

    @GetMapping("/sku/{sku}")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER', 'MANAGER')")
    public InventoryItemResponse getBySku(@PathVariable String sku) {
        return inventoryService.getBySku(sku);
    }

    @GetMapping("/transactions")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER', 'MANAGER')")
    public PagedResponse<InventoryTransactionResponse> getTransactions(
            @RequestParam(required = false) Long variantId,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String sku,
            @RequestParam(required = false) StockMovementType type,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        return inventoryService.getTransactions(variantId, productId, sku, type, pageable);
    }

    @PostMapping("/stock-in")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER')")
    public InventoryTransactionResponse addStock(
            @Valid @RequestBody InventoryStockChangeRequest request) {

        return inventoryService.addStock(request);
    }

    @PostMapping("/stock-out")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER')")
    public InventoryTransactionResponse reduceStock(
            @Valid @RequestBody InventoryStockChangeRequest request) {

        return inventoryService.reduceStock(request);
    }

    @PostMapping("/adjustments")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER')")
    public InventoryTransactionResponse adjustStock(
            @Valid @RequestBody InventoryAdjustmentRequest request) {

        return inventoryService.adjustStock(request);
    }
}
