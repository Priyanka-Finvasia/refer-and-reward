package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.finvasia.refer.reward.data.constants.Constants;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
public class CustomerEventRequest {

    @JsonProperty("mobileNumber")
    @JsonAlias("mobile_number")
    @NotNull(message = "mobile_number is mandatory")
    @Pattern(regexp = Constants.RegexpPattern.MOBILE_PATTERN, message = "mobile_number is not valid.")
    private String mobileNumber;

    @JsonProperty("activityId")
    @JsonAlias("activity_id")
    @NotNull(message = "activity_id is mandatory")
    private String activityId;

    @JsonProperty("eventType")
    @JsonAlias("event_type")
    private String eventType;

    @JsonProperty("accountNumber")
    @JsonAlias("account_number")
    private String accountNumber;

    @JsonProperty("fipId")
    @JsonAlias("fip_id")
    private String fipId;

    @JsonProperty("requestId")
    @JsonAlias("request_id")
    private String requestId;

}
