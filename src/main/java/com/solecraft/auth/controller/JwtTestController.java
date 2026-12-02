package com.solecraft.auth.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class JwtTestController {

    @GetMapping("/customer/test")
    public String customerTest() {
        return "Customer JWT authentication successful!";
    }

    @GetMapping("/admin/test")
    public String adminTest() {
        return "Admin JWT authentication successful!";
    }

    @GetMapping("/manager/test")
    public String managerTest() {
        return "Manager JWT authentication successful!";
    }
}