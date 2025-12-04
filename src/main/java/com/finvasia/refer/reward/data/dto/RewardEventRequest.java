package com.finvasia.refer.reward.data.dto;

import lombok.Data;

@Data
public class RewardEventRequest {
    private String mobileNumber;
    private double transactionAmount;
    private String transactionType;
    private String transactionSubType;
    private String transactionId;
    private String eventType;
    private String moduleType;
}
