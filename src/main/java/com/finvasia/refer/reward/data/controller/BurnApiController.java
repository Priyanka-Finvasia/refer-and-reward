package com.finvasia.refer.reward.data.controller;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.refer.reward.data.constants.Constants.ReferAndRewardDataServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants;
import com.finvasia.refer.reward.data.dto.CheckBalanceDataResponse;
import com.finvasia.refer.reward.data.dto.CustomerBurnApiRequest;
import com.finvasia.refer.reward.data.dto.StringMessageResponse;
import com.finvasia.refer.reward.data.service.BurnDataService;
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
public class BurnApiController extends GenericController {

    private final BurnDataService burnDataService;

    public BurnApiController(
        BurnDataService burnDataService) {
        this.burnDataService = burnDataService;
    }

    @PostMapping(ReferAndRewardDataServiceApi.CHECK_BALANCE)
    public ResponseEntity<ResponseBO<CheckBalanceDataResponse>> checkBalance(
        @Valid @NotNull @RequestBody CustomerBurnApiRequest customerBurnApiRequest,
        HttpServletRequest httpServletRequest) throws Exception {
        CheckBalanceDataResponse checkBalanceDataResponse = burnDataService.getBalanceCheck(
            customerBurnApiRequest);
        return sendResponse(checkBalanceDataResponse
            , ResponseMessageConstants.RESPONSE_SUCCESS,
            httpServletRequest);
    }

    @PostMapping(ReferAndRewardDataServiceApi.INITIATE_ORDER)
    public ResponseEntity<ResponseBO<Object>> i(
        @Valid @NotNull @RequestBody CustomerBurnApiRequest customerBurnApiRequest,
        HttpServletRequest httpServletRequest) throws Exception {
        String epayTransactionId = burnDataService.initiateAndConfirmOrder(
            customerBurnApiRequest);
        return sendResponse(StringMessageResponse.builder()
                .message(ResponseMessageConstants.ORDER_CONFIRM_SUCCESS)
                .build(), ResponseMessageConstants.RESPONSE_SUCCESS,
            httpServletRequest);
    }

}
