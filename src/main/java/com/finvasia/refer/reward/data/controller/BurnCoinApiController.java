package com.finvasia.refer.reward.data.controller;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.refer.reward.data.constants.Constants.EarnAndBurnServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ReferAndRewardDataServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants;
import com.finvasia.refer.reward.data.dto.BalanceCheckRequest;
import com.finvasia.refer.reward.data.dto.CheckBalanceDataResponse;
import com.finvasia.refer.reward.data.dto.CoinBurnRequest;
import com.finvasia.refer.reward.data.dto.StringMessageResponse;
import com.finvasia.refer.reward.data.service.BurnCoinApiService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ReferAndRewardDataServiceApi.API_PREFIX)
@Validated
public class BurnCoinApiController extends GenericController {

    private final BurnCoinApiService burnCoinApiService;

    public BurnCoinApiController(
            BurnCoinApiService burnCoinApiService) {
        this.burnCoinApiService = burnCoinApiService;
    }

    @PostMapping(EarnAndBurnServiceApi.BALANCE_CHECK)
    public ResponseEntity<ResponseBO<CheckBalanceDataResponse>> checkBalance(
            @Valid @NotNull @RequestBody BalanceCheckRequest balanceCheckRequest,
            HttpServletRequest httpServletRequest) {
        CheckBalanceDataResponse checkBalanceDataResponse = burnCoinApiService.getBalanceCheck(
                balanceCheckRequest);
        return sendResponse(checkBalanceDataResponse
                , ResponseMessageConstants.RESPONSE_SUCCESS,
                httpServletRequest);
    }

    @PostMapping(EarnAndBurnServiceApi.BURN_COIN_INITIATE_ORDER)
    public ResponseEntity<ResponseBO<Object>> initiateOrder(
            @Valid @NotNull @RequestBody CoinBurnRequest coinBurnRequest,
            HttpServletRequest httpServletRequest) {
        String response = burnCoinApiService.initiateAndConfirmOrder(
                coinBurnRequest);
        return sendResponse(StringMessageResponse.builder()
                        .message(response)
                        .build(), ResponseMessageConstants.RESPONSE_SUCCESS,
                httpServletRequest);
    }
}


