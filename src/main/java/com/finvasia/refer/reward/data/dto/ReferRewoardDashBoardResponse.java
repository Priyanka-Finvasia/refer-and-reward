package com.finvasia.refer.reward.data.dto;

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
    private String expiryDate;
    private String rewardStatus;
    private String point;
    private boolean isExpired;
    private String rewardDetails;
    private String dayToExipred;
}
