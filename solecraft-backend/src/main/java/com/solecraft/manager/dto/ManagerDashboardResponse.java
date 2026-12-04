package com.solecraft.manager.dto;

import java.util.List;

import com.solecraft.inventory.dto.InventoryItemResponse;
import com.solecraft.inventory.dto.InventorySummaryResponse;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ManagerDashboardResponse {

    private List<String> assignedRoles;
    private long activeProducts;
    private long totalCategories;

    // Inventory stats (populated for ADMIN, MANAGER, INVENTORY_MANAGER)
    private InventorySummaryResponse inventorySummary;
    private List<InventoryItemResponse> lowStockAlerts;

    // Order fulfillment stats (populated for ADMIN, MANAGER, ORDER_MANAGER)
    private Long pendingOrders;
    private Long confirmedOrders;
    private Long packedOrders;
    private Long shippedOrders;
    private Long returnRequestedOrders;
}
