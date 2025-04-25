package com.finvasia.refer.reward.data.controller;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.refer.reward.data.constants.Constants.DashBoardServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants;

import com.finvasia.refer.reward.data.dto.DashboardResponse;
import com.finvasia.refer.reward.data.dto.RewardListRequest;
import com.finvasia.refer.reward.data.service.ReferAndRewardDashboardService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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

        return sendResponse(dashboardResponse, ResponseMessageConstants.RESPONSE_SUCCESS,httpServletRequest);
    }
}
