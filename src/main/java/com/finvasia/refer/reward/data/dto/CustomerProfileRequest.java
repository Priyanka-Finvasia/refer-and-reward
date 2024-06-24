package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.finvasia.refer.reward.data.dto.CommonRequestParameter;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomerProfileRequest extends CommonRequestParameter {

    @JsonProperty("customerName")
    @JsonAlias("customerName")
    private String customerName;
    @JsonProperty("registrationDate")
    @JsonAlias("registrationDate")
    private String registrationDate;
    @JsonProperty("mobileNumber")
    private String mobileNumber;
    @JsonProperty("registrationSource")
    private String registrationSource;
    @JsonProperty("referrerCode")
    private String referrerCode;
    @JsonProperty("referrerProgramType")
    private String referrerProgramType;
    @JsonProperty("customerStatus")
    private String customerStatus;
    @JsonProperty("tier")
    private String tier;
    @JsonProperty("accrualBlackList")
    private String accrualBlackList;
    @JsonProperty("redemptionBlackList")
    private String redemptionBlackList;
    @JsonProperty("email")
    private String email;
}
