package com.solecraft.inventory.entity;

import java.time.LocalDateTime;

import com.solecraft.product.entity.ProductVariant;
import com.solecraft.user.entity.User;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "inventory_transactions",
    indexes = {
        @Index(name = "idx_inv_tx_variant", columnList = "variant_id"),
        @Index(name = "idx_inv_tx_type", columnList = "transaction_type"),
        @Index(name = "idx_inv_tx_created", columnList = "created_at"),
        @Index(name = "idx_inv_tx_order_ref", columnList = "reference_order_number")
    }
)
@Getter
@Setter
@NoArgsConstructor
public class InventoryTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariant productVariant;

    @Column(nullable = false)
    private Integer previousQuantity;

    @Column(nullable = false)
    private Integer quantityChanged;

    @Column(nullable = false)
    private Integer newQuantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 30)
    private StockMovementType transactionType;

    @Column(length = 500)
    private String reason;

    @Column(name = "reference_order_number", length = 50)
    private String referenceOrderNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performed_by_user_id")
    private User performedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
