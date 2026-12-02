package com.solecraft.user.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.role.entity.Role;
import com.solecraft.role.entity.RoleName;
import com.solecraft.role.repository.RoleRepository;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserRoleService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    // Create a new user with a role
    @Transactional
    public User createUser(
            String name,
            String email,
            String password,
            RoleName roleName) {

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already registered");
        }

        Role role = roleRepository.findByRoleName(roleName)
                .orElseThrow(() ->
                        new IllegalArgumentException("Role not found: " + roleName));

        User user = new User();

        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setStatus("ACTIVE");

        user.getRoles().add(role);

        return userRepository.save(user);
    }

    // Assign an additional role to an existing user
    @Transactional
    public User assignRole(String email, RoleName roleName) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found: " + email));

        Role role = roleRepository.findByRoleName(roleName)
                .orElseThrow(() ->
                        new IllegalArgumentException("Role not found: " + roleName));

        user.getRoles().add(role);

        return userRepository.save(user);
    }

    public boolean emailExists(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        return userRepository.existsByEmail(email.trim().toLowerCase());
    }
}