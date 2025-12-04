package com.finvasia.refer.reward.data.dto;

import com.finvasia.refer.reward.data.constants.Constants;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor

public class CustomerReferAndRewardRequest {

    @NotNull(message = "mobile_number is mandatory")
    @Pattern(regexp = Constants.RegexpPattern.MOBILE_PATTERN, message = "mobile_number is not valid.")
    private String mobileNumber;

    @NotNull(message = "customer_name is mandatory")
    @Pattern(regexp = Constants.RegexpPattern.ALPHA_PATTERN, message = "customer_name is invalid")
    private String customerName;

    @NotNull(message = "event_type is mandatory")
    private String eventType;

    private String requestId;
}
