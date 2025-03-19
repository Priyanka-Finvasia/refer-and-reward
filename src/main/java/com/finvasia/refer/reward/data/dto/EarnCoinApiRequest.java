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

import static com.finvasia.refer.reward.data.constants.Constants.RegexpPattern.AMOUNT_PATTERN;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EarnCoinApiRequest {

    @NotNull(message = "score is mandatory")
    @Pattern(regexp = AMOUNT_PATTERN,
            message = "score must be a decimal number with up to 18 digits before the decimal and up to 2 decimal places"
    )
    private String score;

    @JsonProperty("mobileNumber")
    @JsonAlias("mobile_number")
    @NotNull(message = "mobile_number is mandatory")
    @Pattern(regexp = Constants.RegexpPattern.MOBILE_PATTERN, message = "mobile_number is not valid.")
    private String mobileNumber;

}