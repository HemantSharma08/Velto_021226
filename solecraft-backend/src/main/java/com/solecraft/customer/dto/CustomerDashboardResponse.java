package com.solecraft.customer.dto;

import java.math.BigDecimal;
import java.util.List;

import com.solecraft.order.dto.OrderSummaryResponse;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CustomerDashboardResponse {

    private long totalOrders;
    private long activeOrdersCount;
    private long deliveredOrdersCount;
    private int wishlistCount;
    private int cartItemCount;
    private int cartTotalQuantity;
    private BigDecimal cartSubtotal;
    private long savedAddressesCount;
    private List<OrderSummaryResponse> recentOrders;
}
