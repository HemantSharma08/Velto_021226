package com.solecraft.user.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.*;

import com.solecraft.user.dto.ChangePasswordRequest;
import com.solecraft.user.dto.CustomerProfileResponse;
import com.solecraft.user.dto.UpdateProfileRequest;
import com.solecraft.user.service.CustomerProfileService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/customer/profile")
@RequiredArgsConstructor
public class CustomerProfileController {

    private final CustomerProfileService profileService;

    @GetMapping
    public CustomerProfileResponse getProfile() {
        return profileService.getProfile();
    }

    @PutMapping
    public CustomerProfileResponse updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return profileService.updateProfile(request);
    }

    @PostMapping("/change-password")
    public Map<String, Object> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        profileService.changePassword(request);
        return Map.of(
                "success", true,
                "message", "Password updated successfully."
        );
    }
}
