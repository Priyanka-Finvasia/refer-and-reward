package com.finvasia.refer.reward.data.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DashboardSummary {
    private BigDecimal boost = BigDecimal.ZERO;
    private BigDecimal cashback = BigDecimal.ZERO;
    private BigDecimal gold = BigDecimal.ZERO;
}
