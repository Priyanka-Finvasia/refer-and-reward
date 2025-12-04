package com.finvasia.refer.reward.data.dto;

import java.math.BigDecimal;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReferRewardDashboardResponse {
    @SerializedName("referRewardsId")
    private long referRewardsId;
    @SerializedName("rewardType")
    private String rewardType;
    @SerializedName("expiryDate")
    private String expiryDate;
    private boolean isRewardUnlock;
    @SerializedName("rewardEventType")
    private String rewardEventType;
    private boolean isExpired;
    private String message;
    @SerializedName("dayToExpire")
    private String dayToExpire;
    @SerializedName("currencyValue")
    private BigDecimal currencyValue;
}
