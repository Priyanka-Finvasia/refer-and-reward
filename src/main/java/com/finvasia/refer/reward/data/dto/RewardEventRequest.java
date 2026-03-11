package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class RewardEventRequest {
    @JsonProperty("mobileNumber")
    @JsonAlias("mobile_number")
    private String mobileNumber;
    @JsonProperty("transactionAmount")
    @JsonAlias("transaction_amount")
    private double transactionAmount;

    @JsonProperty("transactionType")
    @JsonAlias("transaction_type")
    private String transactionType;

    @JsonProperty("transactionSubType")
    @JsonAlias("transaction_sub_type")
    private String transactionSubType;

    @JsonProperty("transactionId")
    @JsonAlias("transaction_id")
    private String transactionId;

    @JsonProperty("eventType")
    @JsonAlias("event_type")
    private String eventType;

    @JsonProperty("moduleType")
    @JsonAlias("module_type")
    private String moduleType;
}
