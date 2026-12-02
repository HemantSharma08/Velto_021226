package com.solecraft.auth.dto;

import java.util.List;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class LoginResponse {

    private String message;

    private String accessToken;

    private String tokenType;

    private long expiresIn;

    private Long id;

    private String name;

    private String email;

    private String status;

    private List<String> roles;
}