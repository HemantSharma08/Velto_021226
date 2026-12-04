package com.solecraft.order.dto;

import java.time.LocalDateTime;

import com.solecraft.order.entity.OrderStatus;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class OrderStatusHistoryResponse {

    private Long id;
    private OrderStatus previousStatus;
    private OrderStatus newStatus;
    private String remarks;
    private String changedByEmail;
    private LocalDateTime createdAt;
}
