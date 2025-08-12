package com.finvasia.refer.reward.data.service;

import com.finvasia.common.exceptions.ExpectationFailedException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.UserReferralDetails;
import com.finvasia.nbdb.repository.UserReferralRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.GetReferralCodeResponse;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.mockObjects.MockReferralReward;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReferralRewardServiceTest {

    @InjectMocks
    private ReferralRewardService referralRewardService;

    @Mock
    private LoggerUtils loggerUtils;
    @Mock
    private PropertiesConfig propertiesConfig;
    @Mock
    private UserProfile userProfile;
    @Mock
    private RandomNumberUtility randomNumberUtility;
    @Mock
    private UserReferralRepository userReferralRepository;
    @Mock
    private RewardEligibilityService rewardEligibilityService;

    private MockReferralReward mockReferralReward;

    private static final String REFERRAL_CODE = "aghr23gh";

    @BeforeEach
    void init() {

        mockReferralReward = new MockReferralReward();

    }

    @Nested
    @DisplayName("ReferralRewardService_GetReferralCodeTestCases")
    class ReferralRewardService_GetReferralCodeTestCases {

        @Test
        @DisplayName("ReferralRewardService_GetReferralCodeTestCases_Success")
        void referralRewardService_GetReferralCodeTestCases_Success() {

            when(userProfile.getNbUserId()).thenReturn(1L);
            when(propertiesConfig.getReferralCodeLength()).thenReturn(8);
            when(randomNumberUtility.generateReferralCode(anyInt())).thenReturn(ReferralRewardServiceTest.REFERRAL_CODE);
            when(userReferralRepository.existsByReferralCode(anyString())).thenReturn(false);
            when(propertiesConfig.getReferralCodeExpiresInDays()).thenReturn(1);
            when(userProfile.getMobileNumber()).thenReturn("9XXXXXXXX8");
            when(rewardEligibilityService.getReferAndRewardData()).thenReturn(Map.of(Constants.StringConstants.REFERRAL_MESSAGE_KEY, Constants.StringConstants.DEFAULT_REFERRAL_MESSAGE));
            when(userReferralRepository.save(any(UserReferralDetails.class))).thenReturn(mockReferralReward.getMockUserReferralDetails(1L, ReferralRewardServiceTest.REFERRAL_CODE, "9XXXXXXXX8", 1));

            GetReferralCodeResponse expectedGetReferralCodeResponse = mockReferralReward.getMockReferralCodeResponse(ReferralRewardServiceTest.REFERRAL_CODE);

            GetReferralCodeResponse actualGetReferralCodeResponse = referralRewardService.getReferralCode();

            assertEquals(expectedGetReferralCodeResponse.getReferralCode(), actualGetReferralCodeResponse.getReferralCode());

        }

        @Test
        @DisplayName("ReferralRewardService_GetReferralCodeTestCases_Success_rewardDataAsEmpty")
        void referralRewardService_GetReferralCodeTestCases_rewardDataAsEmpty() {

            when(userProfile.getNbUserId()).thenReturn(1L);
            when(propertiesConfig.getReferralCodeLength()).thenReturn(8);
            when(randomNumberUtility.generateReferralCode(anyInt())).thenReturn(ReferralRewardServiceTest.REFERRAL_CODE);
            when(userReferralRepository.existsByReferralCode(anyString())).thenReturn(false);
            when(propertiesConfig.getReferralCodeExpiresInDays()).thenReturn(1);
            when(userProfile.getMobileNumber()).thenReturn("9XXXXXXXX8");
            when(rewardEligibilityService.getReferAndRewardData()).thenReturn(Collections.emptyMap());
            when(userReferralRepository.save(any(UserReferralDetails.class))).thenReturn(mockReferralReward.getMockUserReferralDetails(1L, ReferralRewardServiceTest.REFERRAL_CODE, "9XXXXXXXX8", 1));

            GetReferralCodeResponse expectedGetReferralCodeResponse = mockReferralReward.getMockReferralCodeResponse(ReferralRewardServiceTest.REFERRAL_CODE);

            GetReferralCodeResponse actualGetReferralCodeResponse = referralRewardService.getReferralCode();

            assertEquals(expectedGetReferralCodeResponse.getReferralCode(), actualGetReferralCodeResponse.getReferralCode());

        }

        @Test
        @DisplayName("ReferralRewardService_GetReferralCodeTestCases_Success_referralMessageAsEmptyString")
        void referralRewardService_GetReferralCodeTestCases_referralMessageAsEmptyString() {

            when(userProfile.getNbUserId()).thenReturn(1L);
            when(propertiesConfig.getReferralCodeLength()).thenReturn(8);
            when(randomNumberUtility.generateReferralCode(anyInt())).thenReturn(ReferralRewardServiceTest.REFERRAL_CODE);
            when(userReferralRepository.existsByReferralCode(anyString())).thenReturn(false);
            when(propertiesConfig.getReferralCodeExpiresInDays()).thenReturn(1);
            when(userProfile.getMobileNumber()).thenReturn("9XXXXXXXX8");
            when(rewardEligibilityService.getReferAndRewardData()).thenReturn(Map.of(Constants.StringConstants.REFERRAL_MESSAGE_KEY, ""));
            when(userReferralRepository.save(any(UserReferralDetails.class))).thenReturn(mockReferralReward.getMockUserReferralDetails(1L, ReferralRewardServiceTest.REFERRAL_CODE, "9XXXXXXXX8", 1));

            GetReferralCodeResponse expectedGetReferralCodeResponse = mockReferralReward.getMockReferralCodeResponse(ReferralRewardServiceTest.REFERRAL_CODE);

            GetReferralCodeResponse actualGetReferralCodeResponse = referralRewardService.getReferralCode();

            assertEquals(expectedGetReferralCodeResponse.getReferralCode(), actualGetReferralCodeResponse.getReferralCode());

        }

        @Test
        @DisplayName("ReferralRewardService_GetReferralCodeTestCases_Failure_ReferralCodeAlreadyExistsInDb")
        void referralRewardService_GetReferralCodeTestCases_Failure_ReferralCodeAlreadyExistsInDb() {

            when(userProfile.getNbUserId()).thenReturn(1L);
            when(propertiesConfig.getReferralCodeLength()).thenReturn(8);
            when(randomNumberUtility.generateReferralCode(anyInt())).thenReturn(ReferralRewardServiceTest.REFERRAL_CODE, ReferralRewardServiceTest.REFERRAL_CODE, ReferralRewardServiceTest.REFERRAL_CODE, ReferralRewardServiceTest.REFERRAL_CODE, ReferralRewardServiceTest.REFERRAL_CODE);
            when(userReferralRepository.existsByReferralCode(anyString())).thenReturn(true, true, true, true, true);

            ExpectationFailedException expectationFailedException = assertThrows(ExpectationFailedException.class, () -> referralRewardService.getReferralCode());

            assertEquals(ReferAndRewardDataServiceErrorMessageCodeEnum.REFERRAL_CODE_GENERATION_FAILED.getMessage(), expectationFailedException.getMessage());

        }

        @Test
        @DisplayName("ReferralRewardService_GetReferralCodeTestCases_Failure_ErrorWhileSavingInDb")
        void referralRewardService_GetReferralCodeTestCases_Failure_ErrorWhileSavingInDb() {

            when(userProfile.getNbUserId()).thenReturn(1L);
            when(propertiesConfig.getReferralCodeLength()).thenReturn(8);
            when(randomNumberUtility.generateReferralCode(anyInt())).thenReturn(ReferralRewardServiceTest.REFERRAL_CODE);
            when(userReferralRepository.existsByReferralCode(anyString())).thenReturn(false);
            when(propertiesConfig.getReferralCodeExpiresInDays()).thenReturn(1);
            when(userProfile.getMobileNumber()).thenReturn("9XXXXXXXX8");
            when(userReferralRepository.save(any(UserReferralDetails.class))).thenThrow(new RuntimeException());

            ExpectationFailedException expectationFailedException = assertThrows(ExpectationFailedException.class, () -> referralRewardService.getReferralCode());

            assertEquals(ReferAndRewardDataServiceErrorMessageCodeEnum.REFERRAL_CODE_GENERATION_FAILED.getMessage(), expectationFailedException.getMessage());

        }

    }
}
