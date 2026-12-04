package com.solecraft.user.dto;

import java.time.LocalDateTime;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CustomerProfileResponse {

    private Long id;
    private String name;
    private String email;
    private String phone;
    private String status;
    private List<String> roles;
    private LocalDateTime createdAt;
}
