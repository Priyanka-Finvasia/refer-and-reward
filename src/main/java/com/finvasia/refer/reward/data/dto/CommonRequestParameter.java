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
public class CommonRequestParameter {

    @SerializedName("requestId")
    private String requestId;
    @SerializedName("uniqueCustomerId")
    private String uniqueCustomerId;

}
