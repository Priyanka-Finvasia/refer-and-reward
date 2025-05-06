package com.finvasia.refer.reward.data.dto;

import java.util.List;
import lombok.Data;

@Data
public class RewardTransactionHistory {

    private List<StatementResponse> boostList;
    private List<StatementResponse> cashBackList;
}
