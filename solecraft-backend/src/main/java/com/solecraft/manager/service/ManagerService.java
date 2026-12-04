package com.solecraft.manager.service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.category.repository.CategoryRepository;
import com.solecraft.inventory.service.InventoryService;
import com.solecraft.manager.dto.ManagerDashboardResponse;
import com.solecraft.order.entity.OrderStatus;
import com.solecraft.order.repository.OrderRepository;
import com.solecraft.product.entity.ProductStatus;
import com.solecraft.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ManagerService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final InventoryService inventoryService;
    private final OrderRepository orderRepository;

    public ManagerDashboardResponse getDashboard() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Set<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(a -> a.replace("ROLE_", ""))
                .collect(Collectors.toSet());

        boolean canViewInventory = roles.contains("ADMIN")
                || roles.contains("MANAGER")
                || roles.contains("INVENTORY_MANAGER");
        boolean canViewOrders = roles.contains("ADMIN")
                || roles.contains("MANAGER")
                || roles.contains("ORDER_MANAGER");

        ManagerDashboardResponse response = new ManagerDashboardResponse();
        response.setAssignedRoles(roles.stream().sorted().toList());
        response.setActiveProducts(productRepository.countByStatusIgnoreCase(ProductStatus.ACTIVE.name()));
        response.setTotalCategories(categoryRepository.count());

        if (canViewInventory) {
            response.setInventorySummary(inventoryService.getSummary());
            response.setLowStockAlerts(
                    inventoryService.getLowStockItems(null, PageRequest.of(0, 10)).getContent()
            );
        }

        if (canViewOrders) {
            response.setPendingOrders(orderRepository.countByOrderStatus(OrderStatus.PENDING));
            response.setConfirmedOrders(orderRepository.countByOrderStatus(OrderStatus.CONFIRMED));
            response.setPackedOrders(orderRepository.countByOrderStatus(OrderStatus.PACKED));
            response.setShippedOrders(
                    orderRepository.countByOrderStatus(OrderStatus.SHIPPED)
                            + orderRepository.countByOrderStatus(OrderStatus.OUT_FOR_DELIVERY)
            );
            response.setReturnRequestedOrders(orderRepository.countByOrderStatus(OrderStatus.RETURN_REQUESTED));
        }

        return response;
    }
}
