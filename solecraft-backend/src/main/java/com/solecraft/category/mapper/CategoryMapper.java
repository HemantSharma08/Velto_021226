package com.solecraft.category.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import com.solecraft.category.dto.CategoryRequest;
import com.solecraft.category.dto.CategoryResponse;
import com.solecraft.category.entity.Category;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CategoryMapper {

    Category toEntity(CategoryRequest request);

    CategoryResponse toResponse(Category category);

    void updateEntity(CategoryRequest request, @MappingTarget Category category);
}