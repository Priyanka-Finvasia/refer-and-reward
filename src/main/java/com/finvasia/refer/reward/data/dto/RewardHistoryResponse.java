package com.finvasia.refer.reward.data.dto;

import lombok.Data;

@Data
public class RewardHistoryResponse {
    private Long timestamp;
    private String description;
    private String type;
    private int points;
    private String transactionDate;
    private long rewardId;
}