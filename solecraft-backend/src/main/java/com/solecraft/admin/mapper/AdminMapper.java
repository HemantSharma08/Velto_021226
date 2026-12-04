package com.solecraft.admin.mapper;

import java.util.List;
import java.util.Set;

import org.mapstruct.Mapper;

import com.solecraft.admin.dto.AdminUserResponse;
import com.solecraft.role.entity.Role;
import com.solecraft.user.entity.User;

@Mapper(componentModel = "spring")
public interface AdminMapper {

    AdminUserResponse toUserResponse(User user);

    default List<String> mapRoles(Set<Role> roles) {
        if (roles == null) {
            return List.of();
        }
        return roles.stream()
                .map(r -> r.getRoleName().name())
                .sorted()
                .toList();
    }
}
