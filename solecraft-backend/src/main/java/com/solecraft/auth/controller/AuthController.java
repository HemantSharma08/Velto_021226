package com.solecraft.auth.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.solecraft.auth.dto.ForgotPasswordRequest;
import com.solecraft.auth.dto.LoginRequest;
import com.solecraft.auth.dto.LoginResponse;
import com.solecraft.auth.dto.RegisterRequest;
import com.solecraft.auth.dto.RegisterResponse;
import com.solecraft.auth.dto.ResetPasswordRequest;
import com.solecraft.auth.service.AuthService;
import com.solecraft.auth.service.PasswordResetService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        RegisterResponse response =
                authService.registerCustomer(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        passwordResetService.initiatePasswordReset(request);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "If an account exists for that email, password reset instructions have been generated."
        ));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        passwordResetService.resetPassword(request);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Password has been reset successfully."
        ));
    }
}