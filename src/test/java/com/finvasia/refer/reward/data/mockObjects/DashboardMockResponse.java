package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.nbdb.entity.ReferAndReward;
import java.math.BigDecimal;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class DashboardMockResponse {

    public  List<ReferAndReward> getRewardsList(){
        List<ReferAndReward> referAndRewardList = new ArrayList<>();
        ReferAndReward referAndReward = new ReferAndReward();
        referAndReward.setId(1L);
        referAndReward.setRewardType("POINTS");
        referAndReward.setPointStatus("ACTIVE");
        referAndReward.setEventType("EVENT");
        referAndReward.setCurrency("INR");
        referAndReward.setCurrencyValue(new BigDecimal(0));
        referAndReward.setOfferId("OFFER_1");
        referAndReward.setExpiryDate(new Date(System.currentTimeMillis() + 86400000));
        referAndReward.setAccrualDate(new Date());
        referAndRewardList.add(referAndReward);
        return referAndRewardList;
    }

}
