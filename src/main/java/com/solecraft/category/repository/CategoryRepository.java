package com.solecraft.category.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.solecraft.category.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
    
    Optional<Category> findById(Long id);
}