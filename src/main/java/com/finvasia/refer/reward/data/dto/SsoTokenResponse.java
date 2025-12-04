package com.finvasia.refer.reward.data.dto;

import com.finvasia.refer.reward.data.model.SsoAuthTokenResponse;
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
public class SsoTokenResponse {

    @SerializedName("Code")
    private String code;
    @SerializedName("Message")
    private String message;
    @SerializedName("Success")
    private boolean success;
    @SerializedName("Data")
    private SsoAuthTokenResponse data;
    @SerializedName("expires_in")
    private String expiresIn;
    @SerializedName("FailureReasons")
    private List<String> failureReasons;

}
