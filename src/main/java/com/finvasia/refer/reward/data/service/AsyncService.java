package com.finvasia.refer.reward.data.service;

import com.finvasia.refer.reward.data.dto.CustomerEventRequest;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.dto.CustomerTransactionRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class AsyncService {

    private final ReferAndRewardDataService referAndRewardDataService;

    public AsyncService(ReferAndRewardDataService referAndRewardDataService) {
        this.referAndRewardDataService = referAndRewardDataService;
    }

    @Async
    public void processCustomerAsync(
            CustomerReferAndRewardRequest customerReferAndRewardRequest) {
        referAndRewardDataService.processCustomerRequest(
                customerReferAndRewardRequest);
    }

    @Async
    public void processTransactionAsync(CustomerTransactionRequest customerTransactionRequest) {
        referAndRewardDataService.processTransactionRequest(
                customerTransactionRequest);
    }

    @Async
    public void processEventAsync(CustomerEventRequest customerEventRequest) {
        referAndRewardDataService.processEventRequest(
                customerEventRequest);
    }

    public String getUnlockRewards(String referRewardsId){
        return referAndRewardDataService.getUnlockRewards(
            referRewardsId);
    }
}
