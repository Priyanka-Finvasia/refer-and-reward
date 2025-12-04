package com.finvasia.refer.reward.data.dto;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransactionRequest extends CommonRequestParameter {

    @SerializedName("transactionAmount")
    private long transactionAmount;
    @SerializedName("transactionType")
    private String transactionType;
    @SerializedName("transactionId")
    private String transactionId;
    private String product;
    @SerializedName("accountNumber")
    private String accountNumber;
    @SerializedName("transactionDate")
    private String transactionDate;
    private String source;
    @SerializedName("merchantCategoryCode")
    private String merchantCategoryCode;
    @SerializedName("merchantId")
    private String merchantId;
    @SerializedName("merchantName")
    private String merchantName;

}
