package com.solecraft.admin.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.admin.dto.AdminDashboardResponse;
import com.solecraft.admin.dto.AdminUserResponse;
import com.solecraft.admin.dto.BestSellingProductDto;
import com.solecraft.admin.dto.CreateStaffUserRequest;
import com.solecraft.admin.dto.DailySalesPointDto;
import com.solecraft.admin.dto.SalesReportResponse;
import com.solecraft.admin.dto.UpdateUserRolesRequest;
import com.solecraft.admin.dto.UpdateUserStatusRequest;
import com.solecraft.admin.mapper.AdminMapper;
import com.solecraft.admin.repository.AdminUserSpecification;
import com.solecraft.category.repository.CategoryRepository;
import com.solecraft.common.dto.PagedResponse;
import com.solecraft.common.util.SecurityUtils;
import com.solecraft.exception.BadRequestException;
import com.solecraft.exception.DuplicateResourceException;
import com.solecraft.exception.ResourceNotFoundException;
import com.solecraft.inventory.dto.InventoryItemResponse;
import com.solecraft.inventory.dto.InventorySummaryResponse;
import com.solecraft.inventory.service.InventoryService;
import com.solecraft.order.dto.OrderSummaryResponse;
import com.solecraft.order.entity.Order;
import com.solecraft.order.entity.OrderStatus;
import com.solecraft.order.mapper.OrderMapper;
import com.solecraft.order.repository.OrderRepository;
import com.solecraft.product.entity.ProductStatus;
import com.solecraft.product.repository.ProductRepository;
import com.solecraft.role.entity.Role;
import com.solecraft.role.entity.RoleName;
import com.solecraft.role.repository.RoleRepository;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class AdminService {

    private static final Set<String> ALLOWED_USER_SORTS = Set.of("id", "name", "email", "status", "createdAt");

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminMapper adminMapper;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final InventoryService inventoryService;

    @Transactional(readOnly = true)
    public PagedResponse<AdminUserResponse> getUsers(
            String keyword,
            RoleName role,
            String status,
            Pageable pageable) {

        Page<User> page = userRepository.findAll(
                AdminUserSpecification.withFilters(keyword, role, status),
                sanitizeUserPageable(pageable)
        );
        return PagedResponse.from(page.map(adminMapper::toUserResponse));
    }

    @Transactional(readOnly = true)
    public AdminUserResponse getUserById(Long userId) {
        User user = userRepository.findDetailedById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        return adminMapper.toUserResponse(user);
    }

    public AdminUserResponse createStaffUser(CreateStaffUserRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("User already exists with email: " + email);
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone() != null && !request.getPhone().isBlank() ? request.getPhone().trim() : null);
        user.setStatus("ACTIVE");

        for (RoleName roleName : request.getRoles()) {
            Role role = roleRepository.findByRoleName(roleName)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName));
            user.getRoles().add(role);
        }

        return adminMapper.toUserResponse(userRepository.save(user));
    }

    public AdminUserResponse updateUserRoles(Long userId, UpdateUserRolesRequest request) {
        String currentAdminEmail = SecurityUtils.getCurrentUserEmail();
        User user = userRepository.findDetailedById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        if (user.getEmail().equalsIgnoreCase(currentAdminEmail) && !request.getRoles().contains(RoleName.ADMIN)) {
            throw new BadRequestException("You cannot remove your own ADMIN role.");
        }

        user.getRoles().clear();
        for (RoleName roleName : request.getRoles()) {
            Role role = roleRepository.findByRoleName(roleName)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName));
            user.getRoles().add(role);
        }

        return adminMapper.toUserResponse(userRepository.save(user));
    }

    public AdminUserResponse updateUserStatus(Long userId, UpdateUserStatusRequest request) {
        String currentAdminEmail = SecurityUtils.getCurrentUserEmail();
        User user = userRepository.findDetailedById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        String targetStatus = request.getStatus().trim().toUpperCase();
        if (user.getEmail().equalsIgnoreCase(currentAdminEmail) && !"ACTIVE".equals(targetStatus)) {
            throw new BadRequestException("You cannot deactivate or suspend your own account.");
        }

        user.setStatus(targetStatus);
        return adminMapper.toUserResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {
        AdminDashboardResponse dashboard = new AdminDashboardResponse();

        dashboard.setTotalUsers(userRepository.count());
        dashboard.setTotalCustomers(userRepository.countByRoleName(RoleName.CUSTOMER));
        dashboard.setTotalProducts(productRepository.count());
        dashboard.setActiveProducts(productRepository.countByStatusIgnoreCase(ProductStatus.ACTIVE.name()));
        dashboard.setTotalCategories(categoryRepository.count());

        dashboard.setTotalOrders(orderRepository.count());
        dashboard.setPendingOrders(orderRepository.countByOrderStatus(OrderStatus.PENDING));
        dashboard.setProcessingOrders(
                orderRepository.countByOrderStatus(OrderStatus.CONFIRMED)
                        + orderRepository.countByOrderStatus(OrderStatus.PROCESSING)
                        + orderRepository.countByOrderStatus(OrderStatus.PACKED)
        );
        dashboard.setShippedOrders(
                orderRepository.countByOrderStatus(OrderStatus.SHIPPED)
                        + orderRepository.countByOrderStatus(OrderStatus.OUT_FOR_DELIVERY)
        );
        dashboard.setDeliveredOrders(orderRepository.countByOrderStatus(OrderStatus.DELIVERED));
        dashboard.setCancelledOrders(orderRepository.countByOrderStatus(OrderStatus.CANCELLED));

        BigDecimal totalSales = orderRepository.calculateTotalSales();
        dashboard.setTotalSales(totalSales != null ? totalSales : BigDecimal.ZERO);

        InventorySummaryResponse invSummary = inventoryService.getSummary();
        dashboard.setLowStockCount(invSummary.getLowStockCount());
        dashboard.setOutOfStockCount(invSummary.getOutOfStockCount());

        List<InventoryItemResponse> lowStockProducts = inventoryService
                .getLowStockItems(null, PageRequest.of(0, 10))
                .getContent();
        dashboard.setLowStockProducts(lowStockProducts);

        List<OrderSummaryResponse> recentOrders = orderRepository
                .findAll(PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt")))
                .getContent()
                .stream()
                .map(orderMapper::toSummaryResponse)
                .toList();
        dashboard.setRecentOrders(recentOrders);

        dashboard.setBestSellingProducts(fetchBestSellingProducts(5));

        LocalDate today = LocalDate.now();
        dashboard.setSalesChart(buildDailySalesPoints(today.minusDays(6), today));

        return dashboard;
    }

    @Transactional(readOnly = true)
    public SalesReportResponse getSalesReport(LocalDate startDate, LocalDate endDate) {
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        LocalDate start = startDate != null ? startDate : end.minusDays(29);
        if (start.isAfter(end)) {
            throw new BadRequestException("startDate cannot be after endDate.");
        }

        LocalDateTime startDt = start.atStartOfDay();
        LocalDateTime endDt = end.atTime(LocalTime.MAX);

        List<DailySalesPointDto> dailyPoints = buildDailySalesPoints(start, end);
        BigDecimal totalRevenue = orderRepository.calculateSalesBetween(startDt, endDt);
        long paidOrdersCount = dailyPoints.stream().mapToLong(DailySalesPointDto::getOrdersCount).sum();

        SalesReportResponse report = new SalesReportResponse();
        report.setStartDate(start);
        report.setEndDate(end);
        report.setTotalRevenue(totalRevenue != null ? totalRevenue : BigDecimal.ZERO);
        report.setPaidOrdersCount(paidOrdersCount);
        report.setCancelledOrdersCount(orderRepository.countByOrderStatus(OrderStatus.CANCELLED));
        report.setReturnedOrdersCount(orderRepository.countByOrderStatus(OrderStatus.RETURNED));
        report.setDailyBreakdown(dailyPoints);
        report.setBestSellingProducts(fetchBestSellingProducts(10));
        report.setLowStockItems(inventoryService.getLowStockItems(null, PageRequest.of(0, 20)).getContent());
        return report;
    }

    private List<BestSellingProductDto> fetchBestSellingProducts(int limit) {
        List<Object[]> rows = orderRepository.findBestSellingProducts(PageRequest.of(0, limit));
        List<BestSellingProductDto> result = new ArrayList<>();
        for (Object[] row : rows) {
            BestSellingProductDto dto = new BestSellingProductDto();
            dto.setProductId(((Number) row[0]).longValue());
            dto.setProductName((String) row[1]);
            dto.setUnitsSold(((Number) row[2]).longValue());
            dto.setRevenue((BigDecimal) row[3]);
            result.add(dto);
        }
        return result;
    }

    private List<DailySalesPointDto> buildDailySalesPoints(LocalDate start, LocalDate end) {
        List<Order> salesOrders = orderRepository.findSalesOrdersBetween(
                start.atStartOfDay(),
                end.atTime(LocalTime.MAX)
        );

        Map<LocalDate, DailySalesPointDto> map = new LinkedHashMap<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            DailySalesPointDto point = new DailySalesPointDto();
            point.setDate(d);
            point.setOrdersCount(0);
            point.setRevenue(BigDecimal.ZERO);
            map.put(d, point);
        }

        for (Order order : salesOrders) {
            LocalDate orderDate = order.getCreatedAt().toLocalDate();
            DailySalesPointDto point = map.get(orderDate);
            if (point != null) {
                point.setOrdersCount(point.getOrdersCount() + 1);
                point.setRevenue(point.getRevenue().add(order.getTotalAmount()));
            }
        }

        return new ArrayList<>(map.values());
    }

    private Pageable sanitizeUserPageable(Pageable pageable) {
        if (pageable == null) {
            return PageRequest.of(0, 12, Sort.by(Sort.Direction.DESC, "createdAt"));
        }
        int page = Math.max(0, pageable.getPageNumber());
        int size = pageable.getPageSize() <= 0 ? 12 : Math.min(pageable.getPageSize(), 100);
        var safeOrders = pageable.getSort().stream()
                .filter(o -> ALLOWED_USER_SORTS.contains(o.getProperty()))
                .toList();
        Sort sort = safeOrders.isEmpty()
                ? Sort.by(Sort.Direction.DESC, "createdAt")
                : Sort.by(safeOrders);
        return PageRequest.of(page, size, sort);
    }
}
