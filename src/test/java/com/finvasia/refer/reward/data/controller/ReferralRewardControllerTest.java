package com.finvasia.refer.reward.data.controller;

import com.finvasia.common.dto.ResponseBO;
import com.finvasia.refer.reward.data.dto.ApplyReferralCodeRequest;
import com.finvasia.refer.reward.data.dto.GetReferralCodeResponse;
import com.finvasia.refer.reward.data.dto.StringMessageResponse;
import com.finvasia.refer.reward.data.mockObjects.MockReferralReward;
import com.finvasia.refer.reward.data.service.ReferralRewardService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReferralRewardControllerTest {

    @InjectMocks
    private ReferralRewardController referralRewardController;

    @Mock
    private ReferralRewardService referralRewardService;
    @Mock
    private HttpServletRequest httpServletRequest;

    private MockReferralReward mockReferralReward;

    @BeforeEach
    void init() {

        mockReferralReward = new MockReferralReward();

    }

    @Test
    @DisplayName("ReferralRewardController_GetReferralCode_Success")
    void referralRewardController_GetReferralCode_Success() {

        GetReferralCodeResponse getReferralCodeResponse = mockReferralReward.getMockReferralCodeResponse("aghr23gh");

        when(referralRewardService.getReferralCode()).thenReturn(getReferralCodeResponse);

        ResponseBO<GetReferralCodeResponse> responseBO = mockReferralReward.getMockResponseBOForReferralCodeResponse(getReferralCodeResponse);

        ResponseEntity<ResponseBO<GetReferralCodeResponse>> expectedResponseEntity = new ResponseEntity<>(responseBO, HttpStatus.OK);

        ResponseEntity<ResponseBO<GetReferralCodeResponse>> actualResult = referralRewardController.getReferralCode(httpServletRequest);

        assertEquals(Objects.requireNonNull(expectedResponseEntity.getBody()).getData(), Objects.requireNonNull(actualResult.getBody()).getData());

    }

    @Test
    @DisplayName("ReferralRewardController_ApplyReferralCode_Success")
    void referralRewardController_ApplyReferralCode_Success() {

        StringMessageResponse stringMessageResponse = mockReferralReward.getMockApplyReferralCodeResponse();

        ApplyReferralCodeRequest applyReferralCodeRequest = mockReferralReward.getMockApplyReferralCodeRequest();

        when(referralRewardService.applyReferralCode(applyReferralCodeRequest)).thenReturn(stringMessageResponse);

        ResponseBO<StringMessageResponse> responseBO = mockReferralReward.getMockResponseBOForApplyReferralCodeResponse(stringMessageResponse);

        ResponseEntity<ResponseBO<StringMessageResponse>> expectedResponseEntity = new ResponseEntity<>(responseBO, HttpStatus.OK);

        ResponseEntity<ResponseBO<StringMessageResponse>> actualResult = referralRewardController.applyReferral(httpServletRequest,applyReferralCodeRequest);

        assertEquals(Objects.requireNonNull(expectedResponseEntity.getBody()).getData(), Objects.requireNonNull(actualResult.getBody()).getData());

    }

}
