package com.solecraft.review.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.solecraft.review.dto.ReviewResponse;
import com.solecraft.review.entity.Review;

@Mapper(componentModel = "spring")
public interface ReviewMapper {

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "customerName", source = "user.name")
    ReviewResponse toResponse(Review review);
}
