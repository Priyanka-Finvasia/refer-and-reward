package com.finvasia.refer.reward.data.service;

import com.finvasia.refer.reward.data.dto.RewardTransactionHistory;
import com.finvasia.refer.reward.data.dto.StatementResponse;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

public interface TransactionHistoryService {

    RewardTransactionHistory getTransactionHistory(
        TransactionHistoryRequest transactionHistoryRequest, HttpServletRequest httpServletRequest);
}
