package com.solecraft.role.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.solecraft.role.entity.Role;
import com.solecraft.role.entity.RoleName;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByRoleName(RoleName roleName);

    boolean existsByRoleName(RoleName roleName);

}