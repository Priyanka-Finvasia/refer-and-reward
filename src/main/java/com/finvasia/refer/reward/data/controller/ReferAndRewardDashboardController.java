package com.finvasia.refer.reward.data.controller;

import static com.finvasia.refer.reward.data.constants.Constants.RegexpPattern.ID_PATTERN;
import static com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants.RESPONSE_FAILURE;
import static com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants.RESPONSE_SUCCESS;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.refer.reward.data.constants.Constants.DashBoardServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ReferAndRewardDataServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants;

import com.finvasia.refer.reward.data.dto.DashboardResponse;
import com.finvasia.refer.reward.data.dto.RewardListRequest;
import com.finvasia.refer.reward.data.dto.StringMessageResponse;
import com.finvasia.refer.reward.data.service.ReferAndRewardDashboardService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(DashBoardServiceApi.API_PREFIX)
@Validated
public class ReferAndRewardDashboardController extends GenericController {

    private final ReferAndRewardDashboardService dashboardService;


    public ReferAndRewardDashboardController(ReferAndRewardDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @PostMapping(DashBoardServiceApi.REWARD_LIST)
    public ResponseEntity<ResponseBO<DashboardResponse>> getReferAndRewardList(@Valid  @RequestBody RewardListRequest rewardListRequest, HttpServletRequest httpServletRequest){

        DashboardResponse dashboardResponse = dashboardService.getReferAndRewardList(rewardListRequest);

        return sendResponse(dashboardResponse, RESPONSE_SUCCESS,httpServletRequest);
    }

    @GetMapping(ReferAndRewardDataServiceApi.UNLOCK_REWARDS)
    public ResponseEntity<ResponseBO<StringMessageResponse>> unlockRewards(@RequestParam("refer-rewards-id")

    @Pattern(regexp = ID_PATTERN, message = "refer-rewards-id must be numeric") @NotBlank(message = "refer-rewards-id cannot be empty")

    String referRewardsId, HttpServletRequest httpServletRequest){

        String result =  dashboardService.unlockRewards(referRewardsId) > 0 ? RESPONSE_SUCCESS : RESPONSE_FAILURE;

        return sendResponse(StringMessageResponse.builder().message(result).build(), RESPONSE_SUCCESS,httpServletRequest);
    }

}
