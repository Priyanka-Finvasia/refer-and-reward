package com.finvasia.refer.reward.data.service;

import com.finvasia.refer.reward.data.dto.CustomerEventRequest;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.dto.CustomerTransactionRequest;
import com.finvasia.refer.reward.data.dto.ReferAndRewardResult;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import javax.xml.bind.ValidationException;

@Service
public class AsyncService {

    private final ReferAndRewardDataService referAndRewardDataService;

    public AsyncService(ReferAndRewardDataService referAndRewardDataService) {
        this.referAndRewardDataService = referAndRewardDataService;
    }

    @Async
    public void processCustomerAsync(
            CustomerReferAndRewardRequest customerReferAndRewardRequest) throws ValidationException {
        referAndRewardDataService.processCustomerRequest(customerReferAndRewardRequest);
    }

    public ReferAndRewardResult processTransactionAsync(CustomerTransactionRequest customerTransactionRequest) throws ValidationException {
        return referAndRewardDataService.processTransactionRequest(customerTransactionRequest);

    }

    public ReferAndRewardResult processEventAsync(CustomerEventRequest customerEventRequest) throws ValidationException {
        return referAndRewardDataService.processEventRequest(customerEventRequest);
    }
}
