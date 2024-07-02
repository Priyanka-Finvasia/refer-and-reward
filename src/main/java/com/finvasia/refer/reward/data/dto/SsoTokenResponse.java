package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.finvasia.refer.reward.data.model.SsoAuthTokenResponse;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SsoTokenResponse {

    @JsonProperty("Code")
    private String code;
    @JsonProperty("Message")
    private String message;
    @JsonProperty("Success")
    private boolean success;
    @JsonProperty("Data")
    private SsoAuthTokenResponse data;
    @JsonProperty("expires_in")
    private String expiresIn;

    @JsonProperty("FailureReasons")
    private List<String> failureReasons;

}
