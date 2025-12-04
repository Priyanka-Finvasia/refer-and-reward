package com.finvasia.refer.reward.data.dto;

import com.finvasia.refer.reward.data.model.Payload;
import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommonReferAndRewardResponse {

    @SerializedName("responseCode")
    private int responseCode;
    private String message;
    private Payload payload;
    private Object errors;

}
