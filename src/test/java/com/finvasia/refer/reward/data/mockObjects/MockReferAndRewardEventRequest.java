package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;

public class MockReferAndRewardEventRequest {

    public RewardEventRequest getRewardEventRequest(){

        RewardEventRequest rewardEventRequest = new RewardEventRequest();
         rewardEventRequest.setModuleType(StringConstants.BBPS);
        rewardEventRequest.setEventType("BILL_PAYMENT");
        rewardEventRequest.setTransactionSubType("INSURANCE");
        rewardEventRequest.setMobileNumber("9876543210");
        return rewardEventRequest;
    }


    public RewardEventRequest getBankEventRequest() {
        RewardEventRequest rewardEventRequest = new RewardEventRequest();
        rewardEventRequest.setModuleType(StringConstants.BANK);
        rewardEventRequest.setEventType("BANK_TRANSFER");
        rewardEventRequest.setTransactionSubType("IMPS");
        rewardEventRequest.setMobileNumber("9876543210");
        return rewardEventRequest;
    }
}
