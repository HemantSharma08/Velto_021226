package com.solecraft.shipping.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.solecraft.shipping.entity.Shipment;
import com.solecraft.shipping.entity.ShippingStatus;

public interface ShipmentRepository extends JpaRepository<Shipment, Long> {

    @EntityGraph(attributePaths = {"order"})
    Optional<Shipment> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"order"})
    Optional<Shipment> findByOrderId(Long orderId);

    @EntityGraph(attributePaths = {"order"})
    Optional<Shipment> findByTrackingId(String trackingId);

    boolean existsByOrderId(Long orderId);

    boolean existsByTrackingIdAndIdNot(String trackingId, Long id);

    @EntityGraph(attributePaths = {"order"})
    Page<Shipment> findByShippingStatus(ShippingStatus status, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"order"})
    Page<Shipment> findAll(Pageable pageable);
}
