package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReferRewardDashboardResponse {
    private long referRewardsId;
    private String rewardType;
    private String expiryDate;
    @JsonProperty("is_reward_unlocked")
    private boolean isRewardUnlock;
    private String rewardEventType;
    @JsonProperty("is_expired")
    private boolean isExpired;
    private String message;
    private String dayToExpire;
    private BigDecimal currencyValue;
}
