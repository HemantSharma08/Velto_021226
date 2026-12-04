package com.solecraft.admin.controller;

import java.time.LocalDate;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.solecraft.admin.dto.AdminDashboardResponse;
import com.solecraft.admin.dto.AdminUserResponse;
import com.solecraft.admin.dto.CreateStaffUserRequest;
import com.solecraft.admin.dto.SalesReportResponse;
import com.solecraft.admin.dto.UpdateUserRolesRequest;
import com.solecraft.admin.dto.UpdateUserStatusRequest;
import com.solecraft.admin.service.AdminService;
import com.solecraft.common.dto.PagedResponse;
import com.solecraft.role.entity.RoleName;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/dashboard")
    public AdminDashboardResponse getDashboard() {
        return adminService.getDashboard();
    }

    @GetMapping("/reports")
    public SalesReportResponse getSalesReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        return adminService.getSalesReport(startDate, endDate);
    }

    @GetMapping("/users")
    public PagedResponse<AdminUserResponse> getUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) RoleName role,
            @RequestParam(required = false) String status,
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        return adminService.getUsers(keyword, role, status, pageable);
    }

    @GetMapping("/users/{userId}")
    public AdminUserResponse getUserById(@PathVariable Long userId) {
        return adminService.getUserById(userId);
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminUserResponse createStaffUser(@Valid @RequestBody CreateStaffUserRequest request) {
        return adminService.createStaffUser(request);
    }

    @PutMapping("/users/{userId}/roles")
    public AdminUserResponse updateUserRoles(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateUserRolesRequest request) {

        return adminService.updateUserRoles(userId, request);
    }

    @PatchMapping("/users/{userId}/status")
    public AdminUserResponse updateUserStatus(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateUserStatusRequest request) {

        return adminService.updateUserStatus(userId, request);
    }
}
