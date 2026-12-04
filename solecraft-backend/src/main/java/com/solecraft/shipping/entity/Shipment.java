package com.solecraft.shipping.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.solecraft.order.entity.Order;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "shipments",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_shipment_order", columnNames = "order_id"),
        @UniqueConstraint(name = "uk_shipment_tracking", columnNames = "tracking_id")
    },
    indexes = {
        @Index(name = "idx_shipment_status", columnList = "shipping_status")
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "tracking_id", nullable = false, length = 80)
    private String trackingId;

    @Column(nullable = false, length = 80)
    private String shippingProvider;

    @Enumerated(EnumType.STRING)
    @Column(name = "shipping_status", nullable = false, length = 30)
    private ShippingStatus shippingStatus = ShippingStatus.LABEL_CREATED;

    private LocalDate estimatedDeliveryDate;

    private LocalDateTime shippedAt;

    private LocalDateTime deliveredAt;

    @Column(length = 150)
    private String currentLocation;

    @Column(length = 500)
    private String remarks;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
