package com.solecraft.auth.mapper;

import java.util.List;
import java.util.Set;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.solecraft.auth.dto.RegisterRequest;
import com.solecraft.auth.dto.RegisterResponse;
import com.solecraft.role.entity.Role;
import com.solecraft.user.entity.User;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "roles", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    User toEntity(RegisterRequest request);

    RegisterResponse toResponse(User user);

    default List<String> mapRoles(Set<Role> roles) {
        return roles.stream()
                .map(role -> role.getRoleName().name())
                .toList();
    }
}