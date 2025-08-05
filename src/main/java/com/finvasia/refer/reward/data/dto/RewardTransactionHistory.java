package com.finvasia.refer.reward.data.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RewardTransactionHistory {
    private long totalCount;
    private Map<String, List<RewardHistoryResponse>> boostList;
    private Map<String, List<RewardHistoryResponse>> cashBackList;
}
