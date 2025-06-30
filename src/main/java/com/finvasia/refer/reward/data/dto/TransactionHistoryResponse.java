package com.finvasia.refer.reward.data.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import lombok.Data;

@Data
public class TransactionHistoryResponse {
    @SerializedName("Code")
    private int code;

    @SerializedName("Message")
    private String message;

    @SerializedName("Success")
    private boolean success;

    @SerializedName("Data")
    private List<RewardHistoryResponse> statementResponses;

}
