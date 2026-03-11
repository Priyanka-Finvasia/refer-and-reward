package com.finvasia.refer.reward.data.dto;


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
public class ApplyReferralCodeRequest {

    @NotNull(message = "referral_code is mandatory")
    @Pattern(regexp = Constants.RegexpPattern.REFERRAL_CODE_REGEX, message = "Invalid referral code. Kindly enter a valid referral code and jumpp ahead !")
    @JsonProperty("referral_code")
    private String referralCode;
}
