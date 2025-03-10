package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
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
public class CheckBalanceDataResponse {

    private String balance;
    @JsonProperty("redeemable_amount")
    private String redeemableAmount;
    @JsonProperty("redeemable_points")
    private String redeemablePoints;
    @JsonProperty("minimumRedeemableAmount")
    private String minimumRedeemableAmount;
    @JsonProperty("minimumRedeemablePoints")
    private String minimumRedeemablePoints;

}
