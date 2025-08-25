package com.finvasia.refer.reward.data.controller;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.common.utils.ErrorCodeUtils;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.constants.Constants.TransactionHistoryApi;
import com.finvasia.refer.reward.data.dto.RewardTransactionHistory;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import com.finvasia.refer.reward.data.service.RewardTransactionHistoryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(TransactionHistoryApi.API_PREFIX)
@Validated
public class TransactionHistoryController extends GenericController {

    private final RewardTransactionHistoryService rewardTransactionHistoryService;

    public TransactionHistoryController(RewardTransactionHistoryService rewardTransactionHistoryService, ErrorCodeUtils errorCodeUtils) {
        super(errorCodeUtils);
        this.rewardTransactionHistoryService = rewardTransactionHistoryService;
    }

    @PostMapping(TransactionHistoryApi.GET_REWARD_TRANSACTION_HISTORY)
    public ResponseEntity<ResponseBO<RewardTransactionHistory>> getRewardTransactionHistory(@RequestBody @Valid TransactionHistoryRequest transactionHistoryRequest, HttpServletRequest httpServletRequest) {

        RewardTransactionHistory transactionHistoryResponse = rewardTransactionHistoryService.getRewardTransactionHistory(transactionHistoryRequest);

        return sendResponse(transactionHistoryResponse, Constants.ResponseMessageConstants.RESPONSE_SUCCESS, httpServletRequest);
    }

}
