package com.solecraft.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class DailySalesPointDto {

    private LocalDate date;
    private long ordersCount;
    private BigDecimal revenue;
}
