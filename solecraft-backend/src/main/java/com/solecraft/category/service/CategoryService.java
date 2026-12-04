package com.solecraft.category.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.category.dto.CategoryRequest;
import com.solecraft.category.dto.CategoryResponse;
import com.solecraft.category.entity.Category;
import com.solecraft.category.mapper.CategoryMapper;
import com.solecraft.category.repository.CategoryRepository;
import com.solecraft.exception.DuplicateResourceException;
import com.solecraft.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    public CategoryResponse createCategory(CategoryRequest request) {

        String trimmedName = request.getName().trim();

        if (categoryRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new DuplicateResourceException("Category already exists: " + trimmedName);
        }

        Category category = categoryMapper.toEntity(request);
        category.setName(trimmedName);
        category.setActive(true);

        Category saved = categoryRepository.save(category);
        return categoryMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories() {

        return categoryRepository.findAll()
                .stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getActiveCategories() {

        return categoryRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Long id) {

        Category category = getCategory(id);
        return categoryMapper.toResponse(category);
    }

    @Transactional(readOnly = true)
    public CategoryResponse getActiveCategoryById(Long id) {

        Category category = categoryRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found with id: " + id)
                );
        return categoryMapper.toResponse(category);
    }

    public CategoryResponse updateCategory(Long id, CategoryRequest request) {

        Category category = getCategory(id);
        String trimmedName = request.getName().trim();

        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(trimmedName, id)) {
            throw new DuplicateResourceException("Category name already exists: " + trimmedName);
        }

        categoryMapper.updateEntity(request, category);
        category.setName(trimmedName);

        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    public void deactivateCategory(Long id) {

        Category category = getCategory(id);
        category.setActive(false);

        categoryRepository.save(category);
    }

    private Category getCategory(Long id) {

        return categoryRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException("Category not found with id: " + id)
                );
    }
}