package com.finvasia.refer.reward.data.dto;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerProfileRequest extends CommonRequestParameter {

    @SerializedName("customerName")
    private String customerName;
    @SerializedName("registrationDate")
    private String registrationDate;
    @SerializedName("mobileNumber")
    private String mobileNumber;
    @SerializedName("registrationSource")
    private String registrationSource;
    @SerializedName("referrerCode")
    private String referrerCode;
    @SerializedName("referrerProgramType")
    private String referrerProgramType;
    @SerializedName("customerStatus")
    private String customerStatus;
    @SerializedName("tier")
    private String tier;
    @SerializedName("accrualBlackList")
    private String accrualBlackList;
    @SerializedName("redemptionBlackList")
    private String redemptionBlackList;
    @SerializedName("email")
    private String email;
}
