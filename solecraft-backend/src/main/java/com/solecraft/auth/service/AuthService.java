package com.solecraft.auth.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.auth.dto.RegisterRequest;
import com.solecraft.auth.dto.RegisterResponse;
import com.solecraft.auth.mapper.UserMapper;
import com.solecraft.exception.EmailAlreadyExistsException;
import com.solecraft.role.entity.Role;
import com.solecraft.role.entity.RoleName;
import com.solecraft.role.repository.RoleRepository;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;


import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import com.solecraft.auth.dto.LoginRequest;
import com.solecraft.auth.dto.LoginResponse;
import com.solecraft.auth.security.CustomUserDetails;
import com.solecraft.auth.security.JwtService;

@Service
@RequiredArgsConstructor
public class AuthService {
	
	private final AuthenticationManager authenticationManager;
	
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    
    private final JwtService jwtService;

    @Transactional
    public RegisterResponse registerCustomer(RegisterRequest request) {

        // 1. Normalize email
        String email = request.getEmail().trim().toLowerCase();

        // 2. Check duplicate email
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(
            		"An account with this email already exists. Please use a different email or log in."
            );
        }

        // 3. Find CUSTOMER role
        Role customerRole = roleRepository
                .findByRoleName(RoleName.CUSTOMER)
                .orElseThrow(() ->
                    new IllegalStateException("CUSTOMER role not found")
                );

        // 4. Convert DTO into Entity using MapStruct
        User user = userMapper.toEntity(request);

        // 5. Set normalized email
        user.setEmail(email);

        // 6. Encode password
        user.setPassword(
            passwordEncoder.encode(request.getPassword())
        );

        // 7. Set default status
        user.setStatus("ACTIVE");

        // 8. Assign CUSTOMER role
        user.getRoles().add(customerRole);

        // 9. Save User
        User savedUser = userRepository.save(user);

        // 10. Convert Entity into Response DTO
        return userMapper.toResponse(savedUser);
    }
    
    public LoginResponse login(LoginRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase();

        // Step 1: Authenticate user credentials
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email,
                        request.getPassword()
                )
        );

        // Step 2: Get authenticated user
        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        // Step 3: Generate JWT token
        String token = jwtService.generateToken(userDetails);

        // Step 4: Prepare response
        LoginResponse response = new LoginResponse();

        response.setMessage("Login successful");
        response.setAccessToken(token);
        response.setTokenType("Bearer");
        response.setExpiresIn(jwtService.getExpirationSeconds());

        response.setId(userDetails.getId());
        response.setName(userDetails.getName());
        response.setEmail(userDetails.getEmail());
        response.setStatus(userDetails.getStatus());

        // Step 5: Add user roles
        List<String> roles = userDetails.getAuthorities()
                .stream()
                .map(authority -> authority.getAuthority()
                        .replace("ROLE_", ""))
                .toList();

        response.setRoles(roles);

        return response;
    }
}