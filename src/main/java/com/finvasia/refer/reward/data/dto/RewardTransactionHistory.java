package com.finvasia.refer.reward.data.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RewardTransactionHistory {
    private long totalCount;
    private List<TransactionHistoryDetail> boostList;
    private List<TransactionHistoryDetail> cashBackList;
    private List<TransactionHistoryDetail> digiGoldList;
}
