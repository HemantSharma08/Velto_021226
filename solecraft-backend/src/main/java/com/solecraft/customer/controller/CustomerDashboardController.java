package com.solecraft.customer.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.solecraft.customer.dto.CustomerDashboardResponse;
import com.solecraft.customer.service.CustomerDashboardService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/customer/dashboard")
@RequiredArgsConstructor
public class CustomerDashboardController {

    private final CustomerDashboardService dashboardService;

    @GetMapping
    public CustomerDashboardResponse getDashboard() {
        return dashboardService.getDashboard();
    }
}
