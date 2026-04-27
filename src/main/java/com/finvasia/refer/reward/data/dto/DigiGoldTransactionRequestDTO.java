package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Builder
@Getter
@Setter
public class DigiGoldTransactionRequestDTO {
    @JsonProperty("user_id")
    private String userId;
    @JsonProperty("gold_amount")
    private BigDecimal goldAmount;
    @JsonProperty("gold_input_type")
    private String goldInputType;
    @JsonProperty("buy_price")
    private BigDecimal buyPrice;
    @JsonProperty("reward_txn_id")
    private String rewardTxnId;
    @JsonProperty("reward_reason")
    private String rewardReason;

}
