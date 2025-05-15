package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;
import io.jsonwebtoken.impl.io.BytesInputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MockReferAndRewardEventRequest {

    public RewardEventRequest getRewardEventRequest(){

        RewardEventRequest rewardEventRequest = new RewardEventRequest();
         rewardEventRequest.setModuleType(StringConstants.BBPS);
        rewardEventRequest.setEventType("BILL_PAYMENT");
        rewardEventRequest.setMobileNumber("9876543210");
        return rewardEventRequest;
    }


    public RewardEventRequest getBankEventRequest() {
        RewardEventRequest rewardEventRequest = new RewardEventRequest();
        rewardEventRequest.setModuleType(StringConstants.BANK);
        rewardEventRequest.setEventType("BANK_TRANSFER");
        rewardEventRequest.setMobileNumber("9876543210");
        return rewardEventRequest;
    }

    public String getMockStringContent() {
        return "{\"BBPS\":{\"SUBTYPE1\":\"50\",\"BillPayments\":[\"1\",\"2\"]},\"BANK\":{\"TRANSFER\":\"50\"}}";
    }

    public Map<String, Object> getMockBbpsCriteria() {
        Map<String, Object> bbpsCriteria = new HashMap<>();
        bbpsCriteria.put("Insurance", "5000.00");
        bbpsCriteria.put("Housing", "3000");
        bbpsCriteria.put("Club", "50000");
        bbpsCriteria.put("Education_Fees", "50000");
        bbpsCriteria.put("BillPayments", List.of("1","2"));
        return bbpsCriteria;
    }
}
