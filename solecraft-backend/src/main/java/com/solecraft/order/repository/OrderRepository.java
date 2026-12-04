package com.solecraft.order.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.solecraft.order.entity.Order;
import com.solecraft.order.entity.OrderStatus;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    Optional<Order> findByOrderNumber(String orderNumber);

    Optional<Order> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

    @EntityGraph(attributePaths = {"user", "shippingAddress", "billingAddress"})
    Optional<Order> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"user"})
    Page<Order> findByUserId(Long userId, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"user"})
    Page<Order> findAll(Specification<Order> spec, Pageable pageable);

    long countByOrderStatus(OrderStatus orderStatus);

    long countByUserId(Long userId);

    long countByUserIdAndOrderStatus(Long userId, OrderStatus orderStatus);

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0)
            FROM Order o
            WHERE o.orderStatus NOT IN (com.solecraft.order.entity.OrderStatus.CANCELLED, com.solecraft.order.entity.OrderStatus.RETURNED)
              AND (o.paymentStatus = com.solecraft.payment.entity.PaymentStatus.SUCCESS
                   OR o.orderStatus = com.solecraft.order.entity.OrderStatus.DELIVERED)
            """)
    BigDecimal calculateTotalSales();

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0)
            FROM Order o
            WHERE o.createdAt >= :start AND o.createdAt <= :end
              AND o.orderStatus NOT IN (com.solecraft.order.entity.OrderStatus.CANCELLED, com.solecraft.order.entity.OrderStatus.RETURNED)
              AND (o.paymentStatus = com.solecraft.payment.entity.PaymentStatus.SUCCESS
                   OR o.orderStatus = com.solecraft.order.entity.OrderStatus.DELIVERED)
            """)
    BigDecimal calculateSalesBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            SELECT o FROM Order o
            WHERE o.createdAt >= :start AND o.createdAt <= :end
              AND o.orderStatus NOT IN (com.solecraft.order.entity.OrderStatus.CANCELLED, com.solecraft.order.entity.OrderStatus.RETURNED)
              AND (o.paymentStatus = com.solecraft.payment.entity.PaymentStatus.SUCCESS
                   OR o.orderStatus = com.solecraft.order.entity.OrderStatus.DELIVERED)
            ORDER BY o.createdAt ASC
            """)
    List<Order> findSalesOrdersBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            SELECT oi.productId, oi.productName, SUM(oi.quantity), SUM(oi.lineTotal)
            FROM OrderItem oi
            JOIN oi.order o
            WHERE o.orderStatus NOT IN (com.solecraft.order.entity.OrderStatus.CANCELLED, com.solecraft.order.entity.OrderStatus.RETURNED)
            GROUP BY oi.productId, oi.productName
            ORDER BY SUM(oi.quantity) DESC
            """)
    List<Object[]> findBestSellingProducts(Pageable pageable);

    @Query("""
            SELECT COUNT(oi) > 0
            FROM OrderItem oi
            JOIN oi.order o
            WHERE o.user.id = :userId
              AND oi.productId = :productId
              AND o.orderStatus = :status
            """)
    boolean existsPurchasedProductForUser(
            @Param("userId") Long userId,
            @Param("productId") Long productId,
            @Param("status") OrderStatus status
    );

    @Query("""
            SELECT COUNT(oi) > 0
            FROM OrderItem oi
            JOIN oi.order o
            WHERE o.id = :orderId
              AND o.user.id = :userId
              AND oi.productId = :productId
              AND o.orderStatus = :status
            """)
    boolean existsPurchasedProductInOrderForUser(
            @Param("orderId") Long orderId,
            @Param("userId") Long userId,
            @Param("productId") Long productId,
            @Param("status") OrderStatus status
    );

    @Query("""
            SELECT o.id
            FROM OrderItem oi
            JOIN oi.order o
            WHERE o.user.id = :userId
              AND oi.productId = :productId
              AND o.orderStatus = :status
            ORDER BY o.createdAt DESC
            """)
    List<Long> findDeliveredOrderIdsForUserAndProduct(
            @Param("userId") Long userId,
            @Param("productId") Long productId,
            @Param("status") OrderStatus status
    );
}
