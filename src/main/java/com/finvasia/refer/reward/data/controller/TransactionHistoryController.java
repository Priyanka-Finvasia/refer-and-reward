package com.finvasia.refer.reward.data.controller;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.refer.reward.data.constants.Constants.TransactionHistoryApi;
import com.finvasia.refer.reward.data.dto.RewardTransactionHistory;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import com.finvasia.refer.reward.data.service.TransactionHistoryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(TransactionHistoryApi.API_PREFIX)
@Validated
@RequiredArgsConstructor
public class TransactionHistoryController extends GenericController {

    private final TransactionHistoryService transactionHistoryService;

    @GetMapping(TransactionHistoryApi.GET_REWARD_TRANSACTION_HISTORY)
    public ResponseEntity<ResponseBO<RewardTransactionHistory>> getTransactionHistory(TransactionHistoryRequest transactionHistoryRequest, HttpServletRequest httpServletRequest){

        RewardTransactionHistory transactionHistoryResponse = transactionHistoryService.getTransactionHistory(transactionHistoryRequest,httpServletRequest);

        return sendResponse(transactionHistoryResponse, "",httpServletRequest);
    }


    @PostMapping(TransactionHistoryApi.GET_REWARD_TRANSACTION_HISTORY_BY_DATE)
    public ResponseEntity<ResponseBO<RewardTransactionHistory>> filterTransactionHistoryByDate(
        @RequestBody @Valid TransactionHistoryRequest transactionHistoryRequest, HttpServletRequest httpServletRequest){

        RewardTransactionHistory transactionHistoryResponse = transactionHistoryService.getTransactionHistory(transactionHistoryRequest,httpServletRequest);

        return sendResponse(transactionHistoryResponse, "",httpServletRequest);
    }
}
