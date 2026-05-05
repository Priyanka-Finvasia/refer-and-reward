package com.finvasia.refer.reward.data.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DigiGoldResponseData extends StringMessageResponse{
    private BigDecimal goldAmount;
}
