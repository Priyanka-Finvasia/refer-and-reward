package com.finvasia.refer.reward.data.service;

import com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants;
import com.finvasia.refer.reward.data.dto.CustomerEventRequest;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.dto.CustomerTransactionRequest;
import com.finvasia.refer.reward.data.dto.StringMessageResponse;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class AsyncService {

    private ReferAndRewardDataService referAndRewardDataService;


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
    public void processTransactionAsync(
        CustomerTransactionRequest CustomerTransactionRequest) {
        referAndRewardDataService.processTransactionRequest(
            CustomerTransactionRequest);
    }

    @Async
    public void processEventAsync(CustomerEventRequest customerEventRequest) {
        referAndRewardDataService.processEventRequest(
            customerEventRequest);
    }
}
