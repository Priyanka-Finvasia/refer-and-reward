package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.finvasia.refer.reward.data.constants.Constants;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CustomerReferAndRewardRequest {

    @JsonProperty("mobileNumber")
    @JsonAlias("mobile_number")
    @NotNull(message = "mobile_number is mandatory")
    @Pattern(regexp = Constants.RegexpPattern.MOBILE_PATTERN, message = "mobile_number is not valid.")
    private String mobileNumber;

    @JsonProperty("customerName")
    @JsonAlias("customer_name")
    @NotNull(message = "customer_name is mandatory")
    @Pattern(regexp = Constants.RegexpPattern.ALPHA_PATTERN, message = "customer_name is invalid")
    private String customerName;

    @JsonProperty("event_type")
    @JsonAlias("event_type")
    @NotNull(message = "event_type is mandatory")
    private String eventType;

    @JsonProperty("requestId")
    @JsonAlias("request_id")
    private String requestId;
}
