package com.solecraft.user.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.solecraft.role.entity.RoleName;
import com.solecraft.user.service.UserRoleService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class DemoUserInitializer implements CommandLineRunner {

    private final UserRoleService userRoleService;

    @Override
    public void run(String... args) {
        String adminEmail = "admin@solecraft.com";
        String managerEmail = "manager@solecraft.com";
        String customerEmail = "customer@solecraft.com";

        // 1. Create Admin if not present
        if (!userRoleService.emailExists(adminEmail)) {
            userRoleService.createUser(
                "Solecraft Admin",
                adminEmail,
                "Admin@123",
                RoleName.ADMIN
            );
            log.info("Seeded demo admin user: {}", adminEmail);
        }

        // 2. Create Manager if not present
        if (!userRoleService.emailExists(managerEmail)) {
            userRoleService.createUser(
                "Solecraft Manager",
                managerEmail,
                "Manager@123",
                RoleName.MANAGER
            );
            log.info("Seeded demo manager user: {}", managerEmail);
        }

        // 3. Create Customer if not present
        if (!userRoleService.emailExists(customerEmail)) {
            userRoleService.createUser(
                "Solecraft Customer",
                customerEmail,
                "Customer@123",
                RoleName.CUSTOMER
            );
            log.info("Seeded demo customer user: {}", customerEmail);
        }

        // 4. Ensure Manager also has INVENTORY_MANAGER role
        userRoleService.assignRole(
            managerEmail,
            RoleName.INVENTORY_MANAGER
        );

        log.info("Demo users and roles check completed.");
    }
}