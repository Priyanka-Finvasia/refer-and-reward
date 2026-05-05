package com.finvasia.refer.reward.data.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
public class DigiGoldResult {
    private boolean success;
    private BigDecimal goldAmount;
}