package com.finvasia.refer.reward.data.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerTransactionRequest {

    private String mobileNumber;

    private long transactionAmount;

    private String transactionType;

    private String transactionSubType;

    private String transactionId;

    private String eventType;

    private String requestId;

}
