package com.finvasia.refer.reward.data.model;

import java.math.BigDecimal;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Reward {

    @SerializedName("denomination")
    private BigDecimal denomination;

    @SerializedName("accrualDate")
    private String accrualDate;

    @SerializedName("expiryDate")
    private String expiryDate;

    @SerializedName("pointStatus")
    private String pointStatus;

    @SerializedName("offerId")
    private String offerId;

    @SerializedName("kind")
    private String kind;

    @SerializedName("currency")
    private String currency;

    @SerializedName("currencyValue")
    private BigDecimal currencyValue;

}
