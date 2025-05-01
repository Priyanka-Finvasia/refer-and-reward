package com.finvasia.refer.reward.data.controller;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.refer.reward.data.constants.Constants.RewardEligibilityApi;
import com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;
import com.finvasia.refer.reward.data.service.RewardEligibilityService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(RewardEligibilityApi.API_PREFIX)
public class RewardEligibilityController extends GenericController {

    private final RewardEligibilityService rewardEligibilityService;

    public RewardEligibilityController(
        RewardEligibilityService internalApiService) {
        this.rewardEligibilityService = internalApiService;
    }

    @PostMapping(RewardEligibilityApi.CHECK_REWARD_ELIGIBILITIES)
    public ResponseEntity<ResponseBO<RewardEventResponse>> checkRewardEligibility(@Valid @RequestBody RewardEventRequest rewardEventRequest,
        HttpServletRequest httpServletRequest){

        RewardEventResponse dashboardResponse = rewardEligibilityService.checkRewardEligibility(rewardEventRequest);

        return sendResponse(dashboardResponse, ResponseMessageConstants.RESPONSE_SUCCESS,httpServletRequest);
    }

    @GetMapping(RewardEligibilityApi.REFRESH_REFER_AND_REWARD_FILE)
    public ResponseEntity<ResponseBO<RewardEventResponse>> refreshRewardFile(HttpServletRequest httpServletRequest){

       rewardEligibilityService.refreshRewardFile();

        return sendResponse(null, ResponseMessageConstants.RESPONSE_SUCCESS,httpServletRequest);
    }
}
