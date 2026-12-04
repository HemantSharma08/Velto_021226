package com.solecraft.cart.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CartResponse {

    private Long id;
    private int totalItems;
    private int totalQuantity;
    private BigDecimal subtotal;
    private BigDecimal estimatedShipping;
    private BigDecimal total;
    private List<CartItemResponse> items;
}
