package com.solecraft.payment.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.solecraft.payment.entity.Payment;
import com.solecraft.payment.entity.PaymentStatus;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @EntityGraph(attributePaths = {"order", "user"})
    Optional<Payment> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"order", "user"})
    List<Payment> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    @EntityGraph(attributePaths = {"order", "user"})
    Page<Payment> findByUserId(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = {"order", "user"})
    Page<Payment> findByPaymentStatus(PaymentStatus status, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"order", "user"})
    Page<Payment> findAll(Pageable pageable);
}
