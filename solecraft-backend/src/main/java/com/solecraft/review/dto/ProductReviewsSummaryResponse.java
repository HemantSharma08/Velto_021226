package com.solecraft.review.dto;

import java.util.Map;

import com.solecraft.common.dto.PagedResponse;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ProductReviewsSummaryResponse {

    private Long productId;
    private double averageRating;
    private long ratingCount;
    private Map<Integer, Long> ratingBreakdown;
    private PagedResponse<ReviewResponse> reviews;
}
