package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.refer.reward.data.model.games.BalanceApiResponse;
import com.finvasia.refer.reward.data.model.games.CheckBalanceDataResponse;
import com.finvasia.refer.reward.data.dto.ConfirmDataResponse;
import com.finvasia.refer.reward.data.dto.ConfirmOrderResponse;
import com.finvasia.refer.reward.data.dto.InitiateOrderDataResponse;
import com.finvasia.refer.reward.data.dto.InitiateOrderResponse;

public class MockBurnCoinApiResponse {

    public InitiateOrderResponse getInitiateOrderResponse(){
        InitiateOrderDataResponse initiateOrderDataResponse = InitiateOrderDataResponse.builder().epayId("epayId").epayLoad("")
            .isPointOnly("false").payByPoints("8.22")
            .build();
        return InitiateOrderResponse.builder().code(200).message("").success(true).data(initiateOrderDataResponse).build();
    }

    public ConfirmOrderResponse getConfirmOrderResponse(){
        ConfirmDataResponse confirmDataResponse = ConfirmDataResponse.builder().epayId("12").epayTxnId("abc12").paidByPoints(true).build();
        return ConfirmOrderResponse.builder().code(200).message("").success(true).data(confirmDataResponse).build();
    }

    public BalanceApiResponse getBalanceApiResponse(){
        CheckBalanceDataResponse checkBalanceDataResponse = CheckBalanceDataResponse.builder().balance("12.10").redeemableAmount("7.63")
            .redeemablePoints("7.0").minimumRedeemablePoints("1.00").minimumRedeemableAmount("1.00").build();
        return BalanceApiResponse.builder().code(200).message("").success(true).data(checkBalanceDataResponse).build();
    }

}