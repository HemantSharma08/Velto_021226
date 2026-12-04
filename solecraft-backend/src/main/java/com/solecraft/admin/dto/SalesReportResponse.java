package com.solecraft.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.solecraft.inventory.dto.InventoryItemResponse;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class SalesReportResponse {

    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalRevenue;
    private long paidOrdersCount;
    private long cancelledOrdersCount;
    private long returnedOrdersCount;
    private List<DailySalesPointDto> dailyBreakdown;
    private List<BestSellingProductDto> bestSellingProducts;
    private List<InventoryItemResponse> lowStockItems;
}
