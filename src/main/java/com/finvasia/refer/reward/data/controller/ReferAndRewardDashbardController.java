package com.finvasia.refer.reward.data.controller;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.refer.reward.data.constants.Constants.DashBardServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants;
import com.finvasia.refer.reward.data.dto.DashboardResponse;
import com.finvasia.refer.reward.data.dto.RewardListRequest;
import com.finvasia.refer.reward.data.service.DashbardService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(DashBardServiceApi.API_PREFIX)
@Validated
public class ReferAndRewardDashbardController extends GenericController {

    private final DashbardService dashbardService;

    public ReferAndRewardDashbardController(DashbardService dashbardService) {
        this.dashbardService = dashbardService;
    }

    @PostMapping(DashBardServiceApi.REWARD_LIST)
    public ResponseEntity<ResponseBO<DashboardResponse>> getReferAndRewardList(@RequestBody RewardListRequest rewardListRequest, HttpServletRequest httpServletRequest){

        DashboardResponse dashboardResponse = dashbardService.getReferAndRewardList(rewardListRequest);

        return sendResponse(dashboardResponse, ResponseMessageConstants.RESPONSE_SUCCESS,httpServletRequest);
    }
}
