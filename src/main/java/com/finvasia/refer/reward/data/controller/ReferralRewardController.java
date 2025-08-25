package com.finvasia.refer.reward.data.controller;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.common.utils.ErrorCodeUtils;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.ApplyReferralCodeRequest;
import com.finvasia.refer.reward.data.dto.GetReferralCodeResponse;
import com.finvasia.refer.reward.data.dto.StringMessageResponse;
import com.finvasia.refer.reward.data.service.ReferralRewardService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants.RESPONSE_SUCCESS;

@RestController
@RequestMapping(Constants.ReferralRewardApi.API_PREFIX)
@Validated
public class ReferralRewardController extends GenericController {

    private final ReferralRewardService referralRewardService;

    public ReferralRewardController(ReferralRewardService referralRewardService, ErrorCodeUtils errorCodeUtils) {
        super(errorCodeUtils);
        this.referralRewardService = referralRewardService;
    }

    @GetMapping(Constants.ReferralRewardApi.GET_REFERRAL_CODE_V1_API)
    public ResponseEntity<ResponseBO<GetReferralCodeResponse>> getReferralCode(HttpServletRequest httpServletRequest) {

        GetReferralCodeResponse referralCode = referralRewardService.getReferralCode();

        return sendResponse(referralCode, RESPONSE_SUCCESS, httpServletRequest);
    }

    @PostMapping(Constants.ReferralRewardApi.APPLY_REFERRAL_CODE_V1_API)
    public ResponseEntity<ResponseBO<StringMessageResponse>> applyReferral(HttpServletRequest httpServletRequest, @RequestBody @Valid ApplyReferralCodeRequest applyReferralCodeRequest) {

        StringMessageResponse referralCode = referralRewardService.applyReferralCode(applyReferralCodeRequest);

        return sendResponse(referralCode, RESPONSE_SUCCESS, httpServletRequest);
    }
}
