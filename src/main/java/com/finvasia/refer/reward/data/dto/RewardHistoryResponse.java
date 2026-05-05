package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;

@Data
@JsonInclude(Include.NON_NULL)
public class RewardHistoryResponse {
    private Long timestamp;
    private String description;
    private String type;
    private int points;
    private String transactionDate;
    private long rewardId;
    @JsonProperty("reward_expired")
    private boolean rewardExpired;
    private String rewardType;
    private BigDecimal goldAmount;
}