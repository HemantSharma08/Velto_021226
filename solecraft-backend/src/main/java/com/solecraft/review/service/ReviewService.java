package com.solecraft.review.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.common.dto.PagedResponse;
import com.solecraft.common.util.SecurityUtils;
import com.solecraft.exception.BadRequestException;
import com.solecraft.exception.DuplicateResourceException;
import com.solecraft.exception.ResourceNotFoundException;
import com.solecraft.order.entity.OrderStatus;
import com.solecraft.order.repository.OrderRepository;
import com.solecraft.product.entity.Product;
import com.solecraft.product.repository.ProductRepository;
import com.solecraft.review.dto.CreateReviewRequest;
import com.solecraft.review.dto.ProductReviewsSummaryResponse;
import com.solecraft.review.dto.ReviewResponse;
import com.solecraft.review.dto.UpdateReviewRequest;
import com.solecraft.review.entity.Review;
import com.solecraft.review.mapper.ReviewMapper;
import com.solecraft.review.repository.ReviewRepository;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ReviewService {

    private static final Set<String> ALLOWED_SORTS = Set.of("id", "rating", "createdAt", "updatedAt");

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ReviewMapper reviewMapper;

    public ReviewResponse createReview(CreateReviewRequest request) {
        User customer = getAuthenticatedUser();
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + request.getProductId()));

        Long verifiedOrderId = resolveVerifiedDeliveredOrderId(customer.getId(), product.getId(), request.getOrderId());

        if (reviewRepository.existsByOrderIdAndProductIdAndUserId(verifiedOrderId, product.getId(), customer.getId())) {
            throw new DuplicateResourceException("You have already reviewed this product for this order.");
        }

        Review review = new Review();
        review.setProduct(product);
        review.setUser(customer);
        review.setOrderId(verifiedOrderId);
        review.setRating(request.getRating());
        review.setTitle(request.getTitle() != null && !request.getTitle().isBlank() ? request.getTitle().trim() : null);
        review.setComment(request.getComment().trim());
        review.setVerifiedPurchase(true);
        review.setApproved(true);

        return reviewMapper.toResponse(reviewRepository.save(review));
    }

    public ReviewResponse updateMyReview(Long reviewId, UpdateReviewRequest request) {
        User customer = getAuthenticatedUser();
        Review review = getOwnedReview(reviewId, customer.getId());

        review.setRating(request.getRating());
        review.setTitle(request.getTitle() != null && !request.getTitle().isBlank() ? request.getTitle().trim() : null);
        review.setComment(request.getComment().trim());

        return reviewMapper.toResponse(reviewRepository.save(review));
    }

    public void deleteMyReview(Long reviewId) {
        User customer = getAuthenticatedUser();
        Review review = getOwnedReview(reviewId, customer.getId());
        reviewRepository.delete(review);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ReviewResponse> getMyReviews(Pageable pageable) {
        User customer = getAuthenticatedUser();
        Page<Review> page = reviewRepository.findByUserId(customer.getId(), sanitizePageable(pageable));
        return PagedResponse.from(page.map(reviewMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public ProductReviewsSummaryResponse getProductReviews(Long productId, Pageable pageable) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product not found with id: " + productId);
        }

        Page<Review> page = reviewRepository.findByProductIdAndApprovedTrue(productId, sanitizePageable(pageable));
        Double avg = reviewRepository.findAverageRatingByProductId(productId);
        long count = reviewRepository.countByProductIdAndApprovedTrue(productId);

        Map<Integer, Long> breakdown = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            breakdown.put(star, reviewRepository.countByProductIdAndApprovedTrueAndRating(productId, star));
        }

        ProductReviewsSummaryResponse summary = new ProductReviewsSummaryResponse();
        summary.setProductId(productId);
        summary.setAverageRating(avg != null ? Math.round(avg * 100.0) / 100.0 : 0.0);
        summary.setRatingCount(count);
        summary.setRatingBreakdown(breakdown);
        summary.setReviews(PagedResponse.from(page.map(reviewMapper::toResponse)));
        return summary;
    }

    @Transactional(readOnly = true)
    public PagedResponse<ReviewResponse> getAllReviewsForAdmin(
            Long productId,
            Boolean approved,
            Pageable pageable) {

        Pageable safePageable = sanitizePageable(pageable);
        Page<Review> page;
        if (productId != null) {
            page = reviewRepository.findByProductId(productId, safePageable);
        } else if (approved != null) {
            page = reviewRepository.findByApproved(approved, safePageable);
        } else {
            page = reviewRepository.findAll(safePageable);
        }
        return PagedResponse.from(page.map(reviewMapper::toResponse));
    }

    public ReviewResponse moderateReview(Long reviewId, boolean approved) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + reviewId));
        review.setApproved(approved);
        return reviewMapper.toResponse(reviewRepository.save(review));
    }

    public void deleteReviewByAdmin(Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + reviewId));
        reviewRepository.delete(review);
    }

    private Long resolveVerifiedDeliveredOrderId(Long userId, Long productId, Long requestedOrderId) {
        if (requestedOrderId != null) {
            boolean purchased = orderRepository.existsPurchasedProductInOrderForUser(
                    requestedOrderId, userId, productId, OrderStatus.DELIVERED
            );
            if (!purchased) {
                throw new BadRequestException(
                        "You can only review products from your delivered orders."
                );
            }
            return requestedOrderId;
        }

        List<Long> deliveredOrderIds = orderRepository.findDeliveredOrderIdsForUserAndProduct(
                userId, productId, OrderStatus.DELIVERED
        );
        if (deliveredOrderIds.isEmpty()) {
            throw new BadRequestException(
                    "Verified purchase required: only customers with a DELIVERED order for this product can submit a review."
            );
        }

        return deliveredOrderIds.stream()
                .filter(orderId -> !reviewRepository.existsByOrderIdAndProductIdAndUserId(orderId, productId, userId))
                .findFirst()
                .orElseThrow(() -> new DuplicateResourceException(
                        "You have already reviewed this product for all of your delivered orders."
                ));
    }

    private Review getOwnedReview(Long reviewId, Long userId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + reviewId));
        if (!review.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You do not have permission to modify another customer's review.");
        }
        return review;
    }

    private User getAuthenticatedUser() {
        String email = SecurityUtils.getCurrentUserEmail();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found: " + email));
    }

    private Pageable sanitizePageable(Pageable pageable) {
        if (pageable == null) {
            return PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));
        }
        int page = Math.max(0, pageable.getPageNumber());
        int size = pageable.getPageSize() <= 0 ? 10 : Math.min(pageable.getPageSize(), 100);
        var safeOrders = pageable.getSort().stream()
                .filter(o -> ALLOWED_SORTS.contains(o.getProperty()))
                .toList();
        Sort sort = safeOrders.isEmpty()
                ? Sort.by(Sort.Direction.DESC, "createdAt")
                : Sort.by(safeOrders);
        return PageRequest.of(page, size, sort);
    }
}
