package com.solecraft.admin.dto;

import java.math.BigDecimal;
import java.util.List;

import com.solecraft.inventory.dto.InventoryItemResponse;
import com.solecraft.order.dto.OrderSummaryResponse;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AdminDashboardResponse {

    private long totalUsers;
    private long totalCustomers;
    private long totalProducts;
    private long activeProducts;
    private long totalCategories;

    private long totalOrders;
    private long pendingOrders;
    private long processingOrders;
    private long shippedOrders;
    private long deliveredOrders;
    private long cancelledOrders;

    private BigDecimal totalSales;
    private long lowStockCount;
    private long outOfStockCount;

    private List<InventoryItemResponse> lowStockProducts;
    private List<OrderSummaryResponse> recentOrders;
    private List<BestSellingProductDto> bestSellingProducts;
    private List<DailySalesPointDto> salesChart;
}
