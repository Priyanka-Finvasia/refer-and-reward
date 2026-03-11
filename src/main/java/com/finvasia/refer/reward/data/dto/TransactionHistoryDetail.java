package com.finvasia.refer.reward.data.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class TransactionHistoryDetail {
    private String monthYear;
    private List<RewardHistoryResponse> transactionHistoryResponseList;
}
