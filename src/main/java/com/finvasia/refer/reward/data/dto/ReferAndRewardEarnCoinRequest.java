package com.finvasia.refer.reward.data.dto;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReferAndRewardEarnCoinRequest {

    @SerializedName("requestId")
    private String requestId;
    @SerializedName("uniqueCustomerId")
    private String uniqueCustomerId;
    private String narration;
    @SerializedName("activityDate")
    private String activityDate;
    @SerializedName("activityId")
    private String activityId;
    @SerializedName("activityTime")
    private String activityTime;
    @SerializedName("pointTobePosted")
    private int pointTobePosted;
    @SerializedName("reportIdentifier1")
    private String reportIdentifier1;
    @SerializedName("reportIdentifier2")
    private String reportIdentifier2;
    @SerializedName("pointValidity")
    private int pointValidity;

}