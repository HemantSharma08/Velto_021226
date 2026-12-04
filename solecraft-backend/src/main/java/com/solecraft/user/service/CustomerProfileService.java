package com.solecraft.user.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.common.util.SecurityUtils;
import com.solecraft.exception.BadRequestException;
import com.solecraft.exception.ResourceNotFoundException;
import com.solecraft.user.dto.ChangePasswordRequest;
import com.solecraft.user.dto.CustomerProfileResponse;
import com.solecraft.user.dto.UpdateProfileRequest;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class CustomerProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public CustomerProfileResponse getProfile() {
        User user = getAuthenticatedUser();
        return toResponse(user);
    }

    public CustomerProfileResponse updateProfile(UpdateProfileRequest request) {
        User user = getAuthenticatedUser();
        user.setName(request.getName().trim());
        user.setPhone(request.getPhone() != null && !request.getPhone().isBlank()
                ? request.getPhone().trim()
                : null);

        return toResponse(userRepository.save(user));
    }

    public void changePassword(ChangePasswordRequest request) {
        User user = getAuthenticatedUser();
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BadRequestException("New password must be different from your current password.");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    private User getAuthenticatedUser() {
        String email = SecurityUtils.getCurrentUserEmail();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    private CustomerProfileResponse toResponse(User user) {
        CustomerProfileResponse response = new CustomerProfileResponse();
        response.setId(user.getId());
        response.setName(user.getName());
        response.setEmail(user.getEmail());
        response.setPhone(user.getPhone());
        response.setStatus(user.getStatus());
        response.setRoles(user.getRoles().stream()
                .map(r -> r.getRoleName().name())
                .toList());
        response.setCreatedAt(user.getCreatedAt());
        return response;
    }
}
