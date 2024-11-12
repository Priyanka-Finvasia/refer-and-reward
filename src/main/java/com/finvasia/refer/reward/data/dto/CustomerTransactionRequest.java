package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CustomerTransactionRequest {

    @JsonProperty("mobileNumber")
    @JsonAlias("mobile_number")
    private String mobileNumber;

    @JsonProperty("transactionAmount")
    @JsonAlias("transaction_amount")
    private long transactionAmount;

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

    @JsonProperty("requestId")
    @JsonAlias("request_id")
    private String requestId;

}
