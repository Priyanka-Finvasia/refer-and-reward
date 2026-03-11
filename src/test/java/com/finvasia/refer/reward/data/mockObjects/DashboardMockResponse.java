package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import java.math.BigDecimal;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class DashboardMockResponse {

    public  List<ReferAndReward> getRewardsList(){
        List<ReferAndReward> referAndRewardList = new ArrayList<>();
        ReferAndReward referAndReward = new ReferAndReward();
        RewardTransactionDetail rewardTransactionDetail = new RewardTransactionDetail();
        referAndReward.setId(1L);
        rewardTransactionDetail.setRewardType("POINTS");
        rewardTransactionDetail.setPointStatus("ACTIVE");
        referAndReward.setEventType("EVENT");
        rewardTransactionDetail.setCurrency("INR");
        rewardTransactionDetail.setCurrencyValue(new BigDecimal(0));
        rewardTransactionDetail.setOfferId("OFFER_1");
        rewardTransactionDetail.setExpiryDate(new Date(System.currentTimeMillis() + 86400000));
        rewardTransactionDetail.setAccrualDate(new Date());
        referAndRewardList.add(referAndReward);
        return referAndRewardList;
    }

}
