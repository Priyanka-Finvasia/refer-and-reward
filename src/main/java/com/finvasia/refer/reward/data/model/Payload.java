package com.finvasia.refer.reward.data.model;
import java.util.List;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payload {

    @SerializedName("requestId")
    private String requestId;

    @SerializedName("rewards")
    private List<Reward> rewards;

    @SerializedName("failureReason")
    private String failureReason;

}