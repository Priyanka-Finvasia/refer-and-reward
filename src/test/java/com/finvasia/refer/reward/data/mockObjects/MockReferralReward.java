package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.common.dto.ResponseBO;
import com.finvasia.common.enums.OnboardingRewardEnum;
import com.finvasia.common.utils.DateUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RefereeDetails;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.entity.UserReferralDetails;
import com.finvasia.nbdb.enums.RewardStatus;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.ApplyReferralCodeRequest;
import com.finvasia.refer.reward.data.dto.CustomerProfileRequest;
import com.finvasia.refer.reward.data.dto.GetReferralCodeResponse;
import com.finvasia.refer.reward.data.dto.StringMessageResponse;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;

public class MockReferralReward {

    public GetReferralCodeResponse getMockReferralCodeResponse(String referralCode) {
        return new GetReferralCodeResponse(referralCode, Constants.StringConstants.DEFAULT_REFERRAL_MESSAGE.replace(Constants.StringConstants.REFERRAL_CODE_PLACEHOLDER, referralCode));
    }

    public ResponseBO<GetReferralCodeResponse> getMockResponseBOForReferralCodeResponse(GetReferralCodeResponse getReferralCodeResponse) {

        return new ResponseBO<>(getReferralCodeResponse, null,null, HttpStatus.OK.value(),null, DateUtils.dateToString(new Date()), null, null, null);
    }

    public UserReferralDetails getMockUserReferralDetails(long referrerUserId, String referralCode, String referrerMobileNumber, int expiryDurationInDays) {
        LocalDateTime createdAt = LocalDateTime.now();
        LocalDateTime referralCodeExpiry = createdAt.plusDays(expiryDurationInDays);

        return UserReferralDetails.builder()
                .referrerUserId(referrerUserId)
                .referrerMobileNumber(referrerMobileNumber)
                .referralCode(referralCode)
                .createdAt(createdAt)
                .referralCodeExpiry(referralCodeExpiry)
                .build();
    }

    public StringMessageResponse getMockApplyReferralCodeResponse() {
        return new StringMessageResponse(Constants.StringConstants.REFERRAL_VALIDATED);
    }

    public ApplyReferralCodeRequest getMockApplyReferralCodeRequest() {
        return new ApplyReferralCodeRequest("aghr23gh");
    }

    public ResponseBO<StringMessageResponse> getMockResponseBOForApplyReferralCodeResponse(StringMessageResponse stringMessageResponse) {

        return new ResponseBO<>(stringMessageResponse, null,null, HttpStatus.OK.value(),null, DateUtils.dateToString(new Date()), null, null, null);
    }

    public RefereeDetails getMockRefereeDetails(long refereeUserId, UserReferralDetails userReferralDetails) {
        LocalDateTime createdAt = LocalDateTime.now();

        return RefereeDetails.builder()
                .refereeUserId(refereeUserId)
                .referral(userReferralDetails)
                .refereeAppliedAt(createdAt)
                .build();
    }

    public UserReferralDetails getMockUserReferralDetailsIsUsed(long referrerUserId, String referralCode, String referrerMobileNumber, int expiryDurationInDays, long refereeUserId) {
        LocalDateTime createdAt = LocalDateTime.now();
        LocalDateTime referralCodeExpiry = createdAt.plusDays(expiryDurationInDays);

        return UserReferralDetails.builder()
                .referrerUserId(referrerUserId)
                .referrerMobileNumber(referrerMobileNumber)
                .referralCode(referralCode)
                .createdAt(createdAt)
                .referralCodeExpiry(referralCodeExpiry)
                .refereeUserId(refereeUserId)
                .isUsed(true)
                .rewardStatus(RewardStatus.ISSUED)
                .rewardIssuedAt(LocalDateTime.now())
                .build();
    }

    public UserReferralDetails getMockUserReferralDetailsExpired(long referrerUserId, String referralCode, String referrerMobileNumber, int expiryDurationInDays) {
        LocalDateTime createdAt = LocalDateTime.now().minusDays(expiryDurationInDays);

        return UserReferralDetails.builder()
                .referrerUserId(referrerUserId)
                .referrerMobileNumber(referrerMobileNumber)
                .referralCode(referralCode)
                .createdAt(createdAt)
                .referralCodeExpiry(createdAt)
                .isUsed(true)
                .build();
    }

    public CustomerProfileRequest getMockCustomerProfileRequest(String mobileNumber) {

        CustomerProfileRequest mockCustomerProfileRequest = new CustomerProfileRequest();
        mockCustomerProfileRequest.setMobileNumber(mobileNumber);

        return mockCustomerProfileRequest;

    }

    public RewardTransactionDetail getMockRewardTxnDetailForReferralRewardPointsEarned(String referrerMobileNumber, BigDecimal rewardPoints) {

        return RewardTransactionDetail.builder()
                .id(1L)
                .reward(ReferAndReward.builder()
                        .eventType(OnboardingRewardEnum.REFERRAL_POINTS_EARNED_EVENT.getValue())
                        .mobileNumber(referrerMobileNumber)
                        .build())
                .isUnlockRewardStatus(true)
                .isRedeemed(true)
                .rewardType(Constants.StringConstants.POINT)
                .currency(OnboardingRewardEnum.REWARD_CURRENCY_INR.getValue())
                .currencyValue(rewardPoints)
                .accrualDate(new Date())
                .transactionType(OnboardingRewardEnum.REFERRAL_TRANSACTION_TYPE.getValue())
                .transactionSubType(OnboardingRewardEnum.REFERRAL_REWARD_EARNED_TRANSACTION_SUB_TYPE.getValue())
                .build();
    }

}
