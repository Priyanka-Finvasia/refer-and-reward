package com.finvasia.refer.reward.data.service;

import com.finvasia.refer.reward.data.dto.CustomerEventRequest;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.dto.CustomerTransactionRequest;
import com.finvasia.refer.reward.data.dto.ReferAndRewardResult;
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
        referAndRewardDataService.processCustomerRequest(customerReferAndRewardRequest);
    }

    public ReferAndRewardResult processTransactionAsync(CustomerTransactionRequest customerTransactionRequest) {
        return referAndRewardDataService.processTransactionRequest(customerTransactionRequest);

    }

    public ReferAndRewardResult processEventAsync(CustomerEventRequest customerEventRequest) {
        return referAndRewardDataService.processEventRequest(customerEventRequest);
    }
}
