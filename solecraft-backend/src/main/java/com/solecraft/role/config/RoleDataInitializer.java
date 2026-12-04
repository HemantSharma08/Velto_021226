package com.solecraft.role.config;
import org.springframework.core.annotation.Order;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.solecraft.role.entity.Role;
import com.solecraft.role.entity.RoleName;
import com.solecraft.role.repository.RoleRepository;

import lombok.RequiredArgsConstructor;

@Component
@Order(1)
@RequiredArgsConstructor
public class RoleDataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;

    @Override
    public void run(String... args) {

        for (RoleName roleName : RoleName.values()) {

            if (!roleRepository.existsByRoleName(roleName)) {

                Role role = new Role();
                role.setRoleName(roleName);

                roleRepository.save(role);

                System.out.println("Role inserted: " + roleName);
            }
        }
    }
}