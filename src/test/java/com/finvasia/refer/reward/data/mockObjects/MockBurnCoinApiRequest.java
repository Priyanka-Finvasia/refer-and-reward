package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.refer.reward.data.model.games.BalanceCheckRequest;
import com.finvasia.refer.reward.data.model.games.CoinBurnRequest;
import com.finvasia.refer.reward.data.dto.ConfirmOrderRequest;
import com.finvasia.refer.reward.data.dto.SsoTokenResponse;
import com.finvasia.refer.reward.data.model.SsoAuthTokenResponse;

public class MockBurnCoinApiRequest {

    public CoinBurnRequest getMockCoinBurnRequest(){
        return CoinBurnRequest.builder().amount("10.20").mobileNumber("98******45").build();
    }

    public SsoTokenResponse getSsoToken(){
        SsoAuthTokenResponse ssoAuthTokenResponse = SsoAuthTokenResponse.builder().accessToken("access-token").build();
        return SsoTokenResponse.builder().code("200").success(true).data(ssoAuthTokenResponse).build();
    }

    public ConfirmOrderRequest getMockConfirmOrderRequest(){
        return ConfirmOrderRequest.builder().epayId("epay-id").otp("0123").build();
    }

    public BalanceCheckRequest getBalanceCheckRequest(){
        return BalanceCheckRequest.builder().mobileNumber("98******45").build();
    }


}