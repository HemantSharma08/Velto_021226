package com.solecraft.admin.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BestSellingProductDto {

    private Long productId;
    private String productName;
    private long unitsSold;
    private BigDecimal revenue;
}
