package com.solecraft.review.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.solecraft.review.entity.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByOrderIdAndProductIdAndUserId(Long orderId, Long productId, Long userId);

    @EntityGraph(attributePaths = {"user", "product"})
    Page<Review> findByProductIdAndApprovedTrue(Long productId, Pageable pageable);

    @EntityGraph(attributePaths = {"user", "product"})
    Page<Review> findByUserId(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = {"user", "product"})
    Page<Review> findByProductId(Long productId, Pageable pageable);

    @EntityGraph(attributePaths = {"user", "product"})
    Page<Review> findByApproved(boolean approved, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"user", "product"})
    Page<Review> findAll(Pageable pageable);

    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM Review r WHERE r.product.id = :productId AND r.approved = true")
    Double findAverageRatingByProductId(@Param("productId") Long productId);

    long countByProductIdAndApprovedTrue(Long productId);

    long countByProductIdAndApprovedTrueAndRating(Long productId, Integer rating);
}
