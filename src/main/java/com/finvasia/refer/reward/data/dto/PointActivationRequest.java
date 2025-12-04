package com.finvasia.refer.reward.data.dto;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PointActivationRequest {

    @SerializedName("requestId")
    private String requestId;

    @SerializedName("uniqueCustomerId")
    private String uniqueCustomerId;

    @SerializedName("transactionDate")
    private String transactionDate;

    private String source;

    @SerializedName("transactionId")
    private String transactionId;

    @SerializedName("originalTransactionId")
    private String originalTransactionId;

    @SerializedName("offerId")
    private String offerId;

    @SerializedName("activityDate")
    private String activityDate;

    @SerializedName("originalActivityId")
    private String originalActivityId;

    @SerializedName("activityId")
    private String activityId;

}
