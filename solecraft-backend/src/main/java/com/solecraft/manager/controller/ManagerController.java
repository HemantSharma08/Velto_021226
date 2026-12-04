package com.solecraft.manager.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.solecraft.admin.dto.SalesReportResponse;
import com.solecraft.admin.service.AdminService;
import com.solecraft.manager.dto.ManagerDashboardResponse;
import com.solecraft.manager.service.ManagerService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/manager")
@RequiredArgsConstructor
public class ManagerController {

    private final ManagerService managerService;
    private final AdminService adminService;

    @GetMapping("/dashboard")
    public ManagerDashboardResponse getDashboard() {
        return managerService.getDashboard();
    }

    @GetMapping("/reports")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public SalesReportResponse getReports(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        return adminService.getSalesReport(startDate, endDate);
    }
}
