package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.OnboardingRewardEnum;
import com.finvasia.common.exceptions.BadRequestException;
import com.finvasia.common.exceptions.ExpectationFailedException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.model.UserData;
import com.finvasia.nbauth.service.AuthS3Service;
import com.finvasia.nbdb.entity.RefereeDetails;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.entity.UserReferralDetails;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RefereeRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.nbdb.repository.UserReferralRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.ApplyReferralCodeRequest;
import com.finvasia.refer.reward.data.dto.CustomerProfileRequest;
import com.finvasia.refer.reward.data.dto.GetReferralCodeResponse;
import com.finvasia.refer.reward.data.dto.StringMessageResponse;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.mockObjects.MockReferralReward;
import com.finvasia.refer.reward.data.mockObjects.MockUserData;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.model.WebEngageEvent;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import com.google.gson.Gson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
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
    @Mock
    private RefereeRepository refereeRepository;
    @Mock
    private AuthS3Service authS3Service;
    @Mock
    private RewardAsyncService rewardAsyncService;
    @Mock
    private RewardTransactionDetailRepository rewardTransactionDetailRepository;
    @Mock
    private ReferAndRewardRepository referAndRewardRepository;

    private Gson gson;

    private MockReferralReward mockReferralReward;
    private MockUserData mockUserData;

    private static final String REFERRAL_CODE = "aghr23gh";

    @BeforeEach
    void init() {

        mockReferralReward = new MockReferralReward();
        mockUserData = new MockUserData();

        gson = new Gson();

        ReflectionTestUtils.setField(referralRewardService, "gson", gson);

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

    @Nested
    @DisplayName("ReferralRewardService_ApplyReferralCodeTestCases")
    class ReferralRewardService_ApplyReferralCodeTestCases {

        @Test
        @DisplayName("ReferralRewardService_ApplyReferralCodeTestCases_Success")
        void referralRewardService_ApplyReferralCodeTestCases_Success() {

            when(userProfile.getNbUserId()).thenReturn(1L);

            UserReferralDetails mockUserReferralDetails = mockReferralReward.getMockUserReferralDetails(1L, ReferralRewardServiceTest.REFERRAL_CODE, "9XXXXXXXX8", 1);
            when(userReferralRepository.findByReferralCode(REFERRAL_CODE)).thenReturn(Optional.ofNullable(mockUserReferralDetails));
            when(refereeRepository.save(any(RefereeDetails.class))).thenReturn(mockReferralReward.getMockRefereeDetails(1L, mockUserReferralDetails));

            ApplyReferralCodeRequest applyReferralCodeRequest = mockReferralReward.getMockApplyReferralCodeRequest();

            StringMessageResponse expectedApplyReferralCodeResponse = mockReferralReward.getMockApplyReferralCodeResponse();
            StringMessageResponse actualApplyReferralCodeResponse = referralRewardService.applyReferralCode(applyReferralCodeRequest);

            assertEquals(expectedApplyReferralCodeResponse.getMessage(), actualApplyReferralCodeResponse.getMessage());
        }

        @Test
        @DisplayName("ReferralRewardService_ApplyReferralCodeTestCases_IsUsed_Failure")
        void referralRewardService_ApplyReferralCodeTestCases_IsUsed_Failure() {

            when(userProfile.getNbUserId()).thenReturn(1L);
            UserReferralDetails mockUserReferralDetails = mockReferralReward.getMockUserReferralDetailsIsUsed(1L, ReferralRewardServiceTest.REFERRAL_CODE, "9XXXXXXXX8", 1, 2L);
            when(userReferralRepository.findByReferralCode(REFERRAL_CODE)).thenReturn(Optional.ofNullable(mockUserReferralDetails));

            ApplyReferralCodeRequest applyReferralCodeRequest = mockReferralReward.getMockApplyReferralCodeRequest();
            ExpectationFailedException expectationFailedException = assertThrows(ExpectationFailedException.class, () -> referralRewardService.applyReferralCode(applyReferralCodeRequest));

            assertEquals(ReferAndRewardDataServiceErrorMessageCodeEnum.REFERRAL_CODE_ALREADY_USED.getMessage(), expectationFailedException.getMessage());
        }

        @Test
        @DisplayName("ReferralRewardService_ApplyReferralCodeTestCases_ReferralCodeExpired_Failure")
        void referralRewardService_ApplyReferralCodeTestCases_ReferralCodeExpired_Failure() {

            when(userProfile.getNbUserId()).thenReturn(1L);
            UserReferralDetails mockUserReferralDetails = mockReferralReward.getMockUserReferralDetailsExpired(1L, ReferralRewardServiceTest.REFERRAL_CODE, "9XXXXXXXX8", 1);
            when(userReferralRepository.findByReferralCode(REFERRAL_CODE)).thenReturn(Optional.ofNullable(mockUserReferralDetails));

            ApplyReferralCodeRequest applyReferralCodeRequest = mockReferralReward.getMockApplyReferralCodeRequest();
            ExpectationFailedException expectationFailedException = assertThrows(ExpectationFailedException.class, () -> referralRewardService.applyReferralCode(applyReferralCodeRequest));

            assertEquals(ReferAndRewardDataServiceErrorMessageCodeEnum.REFERRAL_CODE_EXPIRED.getMessage(), expectationFailedException.getMessage());
        }

        @Test
        @DisplayName("ReferralRewardService_ApplyReferralCodeTestCases_ExistByReferralCode_Failure")
        void referralRewardService_ApplyReferralCodeTestCases_ExistByReferralCode_Failure() {

            when(userProfile.getNbUserId()).thenReturn(1L);
            when(refereeRepository.existsByRefereeUserId(1L)).thenReturn(true);

            ApplyReferralCodeRequest applyReferralCodeRequest = mockReferralReward.getMockApplyReferralCodeRequest();
            BadRequestException badRequestException = assertThrows(BadRequestException.class, () -> referralRewardService.applyReferralCode(applyReferralCodeRequest));

            assertEquals(ReferAndRewardDataServiceErrorMessageCodeEnum.REFERRAL_CODE_ALREADY_APPLIED_BY_REFEREE.getMessage(), badRequestException.getMessage());
        }
    }

    @Nested
    @DisplayName("ReferralRewardService_CheckIfReferralApplicableTestCases")
    class ReferralRewardService_CheckIfReferralApplicableTestCases {

        @Test
        @DisplayName("ReferralRewardService_CheckIfReferralApplicableTestCases_Success")
        void referralRewardService_CheckIfReferralApplicableTestCases_Success() {

            UserData mockedUserData = mockUserData.getMockUserData(1L, "9XXXXXXXX8");
            UserReferralDetails mockUserReferralDetails = mockReferralReward.getMockUserReferralDetails(1L, ReferralRewardServiceTest.REFERRAL_CODE, "9XXXXXXXX8", 1);
            RefereeDetails expectedRefereeDetails = mockReferralReward.getMockRefereeDetails(1, mockUserReferralDetails);

            when(propertiesConfig.getAuthDataFileS3BasePath()).thenReturn("/data/auth-data/[MOBILE_NUMBER]/data-test.json");
            when(authS3Service.readDataFromS3(anyString())).thenReturn(gson.toJson(mockedUserData));
            when(refereeRepository.findByRefereeUserIdWithParent(anyLong())).thenReturn(Optional.of(expectedRefereeDetails));

            CustomerProfileRequest mockCustomerProfileRequest = mockReferralReward.getMockCustomerProfileRequest("9XXXXXXXX8");

            RefereeDetails actualResponse = referralRewardService.checkIfReferralApplicable(mockCustomerProfileRequest);

            assertEquals(expectedRefereeDetails, actualResponse);

        }

        @Test
        @DisplayName("ReferralRewardService_CheckIfReferralApplicableTestCases_SuccessWithExpiredReferralCode")
        void referralRewardService_CheckIfReferralApplicableTestCases_SuccessWithExpiredReferralCode() {

            UserData mockedUserData = mockUserData.getMockUserData(1L, "9XXXXXXXX8");
            UserReferralDetails mockUserReferralDetails = mockReferralReward.getMockUserReferralDetailsExpired(1L, ReferralRewardServiceTest.REFERRAL_CODE, "9XXXXXXXX8", 1);
            RefereeDetails mockRefereeDetails = mockReferralReward.getMockRefereeDetails(1, mockUserReferralDetails);

            when(propertiesConfig.getAuthDataFileS3BasePath()).thenReturn("/data/auth-data/[MOBILE_NUMBER]/data-test.json");
            when(authS3Service.readDataFromS3(anyString())).thenReturn(gson.toJson(mockedUserData));
            when(refereeRepository.findByRefereeUserIdWithParent(anyLong())).thenReturn(Optional.of(mockRefereeDetails));

            CustomerProfileRequest mockCustomerProfileRequest = mockReferralReward.getMockCustomerProfileRequest("9XXXXXXXX8");

            RefereeDetails actualResponse = referralRewardService.checkIfReferralApplicable(mockCustomerProfileRequest);

            assertNull(actualResponse);

        }

        @Test
        @DisplayName("ReferralRewardService_CheckIfReferralApplicableTestCases_SuccessWithUsedReferralCode")
        void referralRewardService_CheckIfReferralApplicableTestCases_SuccessWithUsedReferralCode() {

            UserData mockedUserData = mockUserData.getMockUserData(1L, "9XXXXXXXX8");
            UserReferralDetails mockUserReferralDetails = mockReferralReward.getMockUserReferralDetailsIsUsed(1L, ReferralRewardServiceTest.REFERRAL_CODE, "9XXXXXXXX8", 1, 2L);
            RefereeDetails mockRefereeDetails = mockReferralReward.getMockRefereeDetails(1, mockUserReferralDetails);

            when(propertiesConfig.getAuthDataFileS3BasePath()).thenReturn("/data/auth-data/[MOBILE_NUMBER]/data-test.json");
            when(authS3Service.readDataFromS3(anyString())).thenReturn(gson.toJson(mockedUserData));
            when(refereeRepository.findByRefereeUserIdWithParent(anyLong())).thenReturn(Optional.of(mockRefereeDetails));

            CustomerProfileRequest mockCustomerProfileRequest = mockReferralReward.getMockCustomerProfileRequest("9XXXXXXXX8");

            RefereeDetails actualResponse = referralRewardService.checkIfReferralApplicable(mockCustomerProfileRequest);

            assertNull(actualResponse);

        }

        @Test
        @DisplayName("ReferralRewardService_CheckIfReferralApplicableTestCases_SuccessWithNoReferralCodeApplied")
        void referralRewardService_CheckIfReferralApplicableTestCases_SuccessWithNoReferralCodeApplied() {

            UserData mockedUserData = mockUserData.getMockUserData(1L, "9XXXXXXXX8");

            when(propertiesConfig.getAuthDataFileS3BasePath()).thenReturn("/data/auth-data/[MOBILE_NUMBER]/data-test.json");
            when(authS3Service.readDataFromS3(anyString())).thenReturn(gson.toJson(mockedUserData));
            when(refereeRepository.findByRefereeUserIdWithParent(anyLong())).thenReturn(Optional.empty());

            CustomerProfileRequest mockCustomerProfileRequest = mockReferralReward.getMockCustomerProfileRequest("9XXXXXXXX8");

            RefereeDetails actualResponse = referralRewardService.checkIfReferralApplicable(mockCustomerProfileRequest);

            assertNull(actualResponse);

        }

        @Test
        @DisplayName("ReferralRewardService_CheckIfReferralApplicableTestCases_Failure_NoUserDataFound")
        void referralRewardService_CheckIfReferralApplicableTestCases_Failure_NoUserDataFound() {

            when(propertiesConfig.getAuthDataFileS3BasePath()).thenReturn("/data/auth-data/[MOBILE_NUMBER]/data-test.json");
            when(authS3Service.readDataFromS3(anyString())).thenReturn(null);

            CustomerProfileRequest mockCustomerProfileRequest = mockReferralReward.getMockCustomerProfileRequest("9XXXXXXXX8");

            ExpectationFailedException expectationFailedException = assertThrows(ExpectationFailedException.class, () -> referralRewardService.checkIfReferralApplicable(mockCustomerProfileRequest));

            assertEquals(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG.getMessage(), expectationFailedException.getMessage());

        }

    }

    @Test
    @DisplayName("ReferralRewardService_markReferralCodeAsUsed_Success")
    void referralRewardService_markReferralCodeAsUsed_Success() {
        UserReferralDetails mockUserReferralDetails = mockReferralReward.getMockUserReferralDetails(1L, ReferralRewardServiceTest.REFERRAL_CODE, "9XXXXXXXX8", 1);
        RefereeDetails refereeDetailsBeforeUpdate = mockReferralReward.getMockRefereeDetails(2, mockUserReferralDetails);

        UserReferralDetails mockUserReferralDetailsAfterUpdate = mockReferralReward.getMockUserReferralDetailsIsUsed(1L, ReferralRewardServiceTest.REFERRAL_CODE, "9XXXXXXXX8", 1, 2L);

        when(referAndRewardRepository.findByEventTypeAndMobileNumber(OnboardingRewardEnum.REFERRAL_POINTS_EARNED_EVENT.getValue(), "9XXXXXXXX8")).thenReturn(Optional.empty());

        when(rewardTransactionDetailRepository.save(any(RewardTransactionDetail.class))).thenReturn(mockReferralReward.getMockRewardTxnDetailForReferralRewardPointsEarned("9XXXXXXXX8", BigDecimal.valueOf(100)));

        doNothing().when(rewardAsyncService).sendEventAndUserAttributeToWebEngage(any(WebEngageEvent.class));

        referralRewardService.markReferralCodeAsUsed(refereeDetailsBeforeUpdate);

        ArgumentCaptor<UserReferralDetails> captor = ArgumentCaptor.forClass(UserReferralDetails.class);
        verify(userReferralRepository, times(1)).save(captor.capture());

        UserReferralDetails actualRefereeDetails = captor.getValue();

        assertEquals(mockUserReferralDetailsAfterUpdate.isUsed(), actualRefereeDetails.isUsed());
        assertEquals(mockUserReferralDetailsAfterUpdate.getRefereeUserId(), actualRefereeDetails.getRefereeUserId());
        assertEquals(mockUserReferralDetailsAfterUpdate.getRewardStatus(), actualRefereeDetails.getRewardStatus());

    }
}
