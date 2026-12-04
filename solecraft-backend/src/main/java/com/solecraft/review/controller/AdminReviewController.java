package com.solecraft.review.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.solecraft.common.dto.PagedResponse;
import com.solecraft.review.dto.ReviewModerationRequest;
import com.solecraft.review.dto.ReviewResponse;
import com.solecraft.review.service.ReviewService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin/reviews")
@RequiredArgsConstructor
public class AdminReviewController {

    private final ReviewService reviewService;

    @GetMapping
    public PagedResponse<ReviewResponse> getAllReviews(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Boolean approved,
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        return reviewService.getAllReviewsForAdmin(productId, approved, pageable);
    }

    @PatchMapping("/{reviewId}/moderate")
    public ReviewResponse moderateReview(
            @PathVariable Long reviewId,
            @Valid @RequestBody ReviewModerationRequest request) {

        return reviewService.moderateReview(reviewId, request.getApproved());
    }

    @DeleteMapping("/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReview(@PathVariable Long reviewId) {
        reviewService.deleteReviewByAdmin(reviewId);
    }
}
