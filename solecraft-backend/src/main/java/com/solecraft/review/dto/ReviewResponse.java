package com.solecraft.review.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ReviewResponse {

    private Long id;
    private Long productId;
    private String productName;
    private Long orderId;
    private Long userId;
    private String customerName;
    private Integer rating;
    private String title;
    private String comment;
    private boolean verifiedPurchase;
    private boolean approved;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
