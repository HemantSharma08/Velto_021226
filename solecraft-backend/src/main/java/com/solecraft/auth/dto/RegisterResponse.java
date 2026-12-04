package com.solecraft.auth.dto;

import java.util.List;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class RegisterResponse {

    private Long id;

    private String name;

    private String email;

    private String status;

    private List<String> roles;

}