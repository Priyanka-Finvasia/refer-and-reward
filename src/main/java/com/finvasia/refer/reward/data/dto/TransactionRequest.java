package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TransactionRequest extends CommonRequestParameter {

    @JsonProperty("transactionAmount")
    private long transactionAmount;
    @JsonProperty("transactionType")
    private String transactionType;
    @JsonProperty("transactionId")
    private String transactionId;
    @JsonProperty("product")
    private String product;
    @JsonProperty("accountNumber")
    private String accountNumber;
    @JsonProperty("transactionDate")
    private String transactionDate;
    @JsonProperty("source")
    private String source;
    @JsonProperty("merchantCategoryCode")
    private String merchantCategoryCode;
    @JsonProperty("merchantId")
    private String merchantId;
    @JsonProperty("merchantName")
    private String merchantName;

}
