package com.finvasia.refer.reward.data.dto;

import lombok.Data;

@Data
public class RewardEventResponse {

    private String eventType;
    private String moduleType;
    private boolean isRewardEligible;
}
