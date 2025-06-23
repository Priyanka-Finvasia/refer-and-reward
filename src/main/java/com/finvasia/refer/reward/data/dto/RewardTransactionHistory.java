package com.finvasia.refer.reward.data.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RewardTransactionHistory {

    private List<RewardHistoryResponse> boostList;
    private List<RewardHistoryResponse> cashBackList;
}
