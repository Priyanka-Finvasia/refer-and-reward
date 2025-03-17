package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.refer.reward.data.dto.AuthTokenResponse;
import com.finvasia.refer.reward.data.dto.CommonReferAndRewardResponse;
import com.finvasia.refer.reward.data.model.Payload;

import java.util.Arrays;

public class ReferAndRewardMockResponse {

    public CommonReferAndRewardResponse getCommonReferAndRewardResponseForCustomerProcess() {
        return CommonReferAndRewardResponse.builder().responseCode(200)
                .message("Data processed successfully")
                .payload(Payload.builder().rewards(Arrays.asList()).requestId("98773*****")
                        .build()).errors(null).build();
    }

    public AuthTokenResponse getAuthTokenResponse() {
        return AuthTokenResponse.builder().accessToken("TqZ4OfjdQ8eG5UNp2EcekSR0qUpymQGp").tokenType("bearer").expiresIn("7200").build();
    }
}
