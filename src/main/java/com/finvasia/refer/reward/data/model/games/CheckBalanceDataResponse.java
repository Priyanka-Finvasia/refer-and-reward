package com.finvasia.refer.reward.data.model.games;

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
public class CheckBalanceDataResponse {

    private String balance;

    private String redeemableAmount;

    private String redeemablePoints;

    private String minimumRedeemableAmount;

    private String minimumRedeemablePoints;

}
