package com.finvasia.refer.reward.data.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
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
public class Reward {

    @JsonProperty("denomination")
    private BigDecimal denomination;

    @JsonProperty("accrualDate")
    private String accrualDate;

    @JsonProperty("expiryDate")
    private String expiryDate;

    @JsonProperty("pointStatus")
    private String pointStatus;

    @JsonProperty("offerId")
    private String offerId;

    @JsonProperty("kind")
    private String kind;

    @JsonProperty("currency")
    private String currency;

    @JsonProperty("currencyValue")
    private BigDecimal currencyValue;

}
