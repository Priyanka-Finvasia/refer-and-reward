package com.finvasia.refer.reward.data.dto;

import lombok.Data;

@Data
public class RewardEventRequest {

    private String eventType;
    private String moduleType;
    private String transactionType;
    private String transactionSubType;
    private String mobileNumber;
    private Double transactionAmount;
    private String transactionId;
}
