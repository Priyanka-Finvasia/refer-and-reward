package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.common.dto.ResponseBO;
import com.finvasia.common.utils.DateUtils;
import com.finvasia.nbdb.entity.UserReferralDetails;
import com.finvasia.refer.reward.data.dto.GetReferralCodeResponse;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.Date;

public class MockReferralReward {

    public GetReferralCodeResponse getMockReferralCodeResponse(String referral) {
        return new GetReferralCodeResponse(referral);
    }

    public ResponseBO<GetReferralCodeResponse> getMockResponseBOForReferralCodeResponse(GetReferralCodeResponse getReferralCodeResponse) {

        return new ResponseBO<>(getReferralCodeResponse, null, true, HttpStatus.OK.value(), DateUtils.dateToString(new Date()), null, null, null);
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
}
