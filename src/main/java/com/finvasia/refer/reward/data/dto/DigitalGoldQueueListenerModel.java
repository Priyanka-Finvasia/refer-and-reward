package com.finvasia.refer.reward.data.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class DigitalGoldQueueListenerModel {

    private String rewardTxnId;
    private BigDecimal goldAmount ;
}
