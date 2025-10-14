package com.finvasia.refer.reward.data.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RewardEventResponse {

    private boolean isRewardEligible;
    private String message;
    private String eventType;
}
