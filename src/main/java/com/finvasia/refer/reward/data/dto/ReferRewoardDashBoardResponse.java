package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReferRewoardDashBoardResponse {
    private String referRewardsId;
    private String rewardType;
    private String expiryDate;
    @JsonProperty("is_reward_locked")
    private boolean isRewardLocked;
    private String rewardEventType;
    @JsonProperty("is_expired")
    private boolean isExpired;
    private String message;
    private String dayToExipred;
}
