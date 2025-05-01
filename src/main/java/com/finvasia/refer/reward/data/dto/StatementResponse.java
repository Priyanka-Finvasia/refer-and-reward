package com.finvasia.refer.reward.data.dto;

import com.google.gson.annotations.SerializedName;
import lombok.Data;

@Data
public class StatementResponse {
    private long timestamp;
    private String description;
    private String type;
    private int points;
    @SerializedName("orderId")
    private String orderId;
    private String transactionDate;
}