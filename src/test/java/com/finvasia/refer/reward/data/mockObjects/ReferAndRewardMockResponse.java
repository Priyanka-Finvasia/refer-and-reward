package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.refer.reward.data.dto.AuthTokenResponse;
import com.finvasia.refer.reward.data.dto.CommonReferAndRewardResponse;
import com.finvasia.refer.reward.data.model.Payload;
import com.finvasia.refer.reward.data.model.Reward;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ReferAndRewardMockResponse {

    public CommonReferAndRewardResponse getCommonReferAndRewardResponseForCustomerProcess() {
        return CommonReferAndRewardResponse.builder().responseCode(200)
            .message("Data processed successfully")
            .payload(Payload.builder().rewards(Arrays.asList()).requestId("98773*****")
                .build()).errors(null).build();
    }


    public CommonReferAndRewardResponse getCommonReferAndRewardResponseForTransactionProcess() {
        List<Reward> rewards = new ArrayList<>();
        rewards.add(Reward.builder().denomination(BigDecimal.valueOf(100)).accrualDate("2024-06-17")
            .expiryDate("2025-06-17").pointStatus("ACTIVE")
            .offerId("SHOONYA_WELCOME_BONUS_ON_FIRST_PAYMENT").kind("POINT").currency("INR")
            .currencyValue(BigDecimal.valueOf(25)).build());
        return CommonReferAndRewardResponse.builder().responseCode(200)
            .message("Data processed successfully")
            .payload(Payload.builder().rewards(rewards).requestId("98773*****")
                .build()).errors(null).build();
    }

    public CommonReferAndRewardResponse getCommonReferAndRewardResponseForEventProcess() {
        List<Reward> rewards = new ArrayList<>();
        rewards.add(Reward.builder().denomination(BigDecimal.valueOf(100)).accrualDate("2024-06-17")
            .expiryDate("2025-06-17").pointStatus("ACTIVE")
            .offerId("SHOONYA_WELCOME_BONUS_ON_FIRST_PAYMENT").kind("POINT").currency("INR")
            .currencyValue(BigDecimal.valueOf(25)).build());
        return CommonReferAndRewardResponse.builder().responseCode(200)
            .message("Data processed successfully")
            .payload(Payload.builder().rewards(rewards).requestId("98773*****")
                .build()).errors(null).build();
    }

    public AuthTokenResponse getAuthTokenResponse(){
        return AuthTokenResponse.builder().accessToken("TqZ4OfjdQ8eG5UNp2EcekSR0qUpymQGp").tokenType("bearer").expiresIn("7200").build();
    }
}
