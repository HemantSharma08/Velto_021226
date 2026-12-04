package com.solecraft.admin.dto;

import java.util.Set;

import com.solecraft.role.entity.RoleName;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateUserRolesRequest {

    @NotEmpty(message = "At least one role must be assigned")
    private Set<RoleName> roles;
}
