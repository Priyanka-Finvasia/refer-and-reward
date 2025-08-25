package com.finvasia.refer.reward.data.controller;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.common.utils.ErrorCodeUtils;
import com.finvasia.refer.reward.data.constants.Constants.EarnAndBurnServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ReferAndRewardDataServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants;
import com.finvasia.refer.reward.data.dto.EarnCoinApiRequest;
import com.finvasia.refer.reward.data.dto.EarnCoinApiResponse;
import com.finvasia.refer.reward.data.service.EarnCoinApiService;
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
public class EarnCoinApiController extends GenericController {

    private final EarnCoinApiService earnCoinApiService;

    public EarnCoinApiController(
            EarnCoinApiService earnCoinApiService, ErrorCodeUtils errorCodeUtils) {
        super(errorCodeUtils);
        this.earnCoinApiService = earnCoinApiService;
    }

    @PostMapping(EarnAndBurnServiceApi.EARN_COIN)
    public ResponseEntity<ResponseBO<EarnCoinApiResponse>> earnCoin(
            @Valid @NotNull @RequestBody EarnCoinApiRequest earnCoinApiRequest, HttpServletRequest httpServletRequest) {
        EarnCoinApiResponse earnCoinApiResponse = earnCoinApiService.earnCoin(earnCoinApiRequest);
        return sendResponse(earnCoinApiResponse, ResponseMessageConstants.RESPONSE_SUCCESS,
                httpServletRequest);
    }

}