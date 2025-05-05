package com.finvasia.refer.reward.data.service;

import com.finvasia.refer.reward.data.dto.RewardTransactionHistory;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import jakarta.servlet.http.HttpServletRequest;

public interface RewardTransactionHistoryService {

    RewardTransactionHistory getRewardTransactionHistory(
        TransactionHistoryRequest transactionHistoryRequest, HttpServletRequest httpServletRequest);
}
