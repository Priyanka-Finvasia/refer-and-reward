package com.finvasia.refer.reward.data.controller;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.refer.reward.data.constants.Constants.InternalApi;
import com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;
import com.finvasia.refer.reward.data.service.ReferAndRewardInternalApiService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(InternalApi.API_PREFIX)
public class InternalApiController extends GenericController {

    private final ReferAndRewardInternalApiService internalApiService;

    public InternalApiController(ReferAndRewardInternalApiService internalApiService) {
        this.internalApiService = internalApiService;
    }

    @PostMapping(InternalApi.CHECK_REWARD_ELIGIBLITIES)
    public ResponseEntity<ResponseBO<RewardEventResponse>> getReferAndRewardList(@Valid @RequestBody RewardEventRequest rewardEventRequest,
        HttpServletRequest httpServletRequest){

        RewardEventResponse dashboardResponse = internalApiService.checkRewardEligibility(rewardEventRequest);

        return sendResponse(dashboardResponse, ResponseMessageConstants.RESPONSE_SUCCESS,httpServletRequest);
    }
}
