package com.finvasia.refer.reward.data.service;

import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class InternalApiService {

    private final PropertiesConfig propertiesConfig;
    private final ReferAndRewardRepository referAndRewardRepository;
    public InternalApiService(PropertiesConfig propertiesConfig,
        ReferAndRewardRepository referAndRewardRepository) {
        this.propertiesConfig = propertiesConfig;
        this.referAndRewardRepository = referAndRewardRepository;
    }

    public RewardEventResponse checkRewardEligibility(RewardEventRequest rewardEventRequest) {
        RewardEventResponse rewardEventResponse = new RewardEventResponse();
        if (StringUtils.hasText(rewardEventRequest.getModuleType())) {

            checkBbpsRewardEligibility(rewardEventRequest,rewardEventResponse);
            checkBankRewarEligibility(rewardEventRequest,rewardEventResponse);
            checkAccountAggregatoryRewarEligibility(rewardEventRequest,rewardEventResponse);
            checOnboardingRewarEligibility(rewardEventRequest,rewardEventResponse);

        }
        rewardEventResponse.setEventType(rewardEventRequest.getEventType());
        rewardEventResponse.setModuleType(rewardEventResponse.getModuleType());
        return rewardEventResponse;
    }

    private void checOnboardingRewarEligibility(RewardEventRequest rewardEventRequest, RewardEventResponse rewardEventResponse) {
    }

    private void checkAccountAggregatoryRewarEligibility(RewardEventRequest rewardEventRequest, RewardEventResponse rewardEventResponse) {
    }

    private void checkBankRewarEligibility(RewardEventRequest rewardEventRequest, RewardEventResponse rewardEventResponse) {
        if(rewardEventRequest.getModuleType().equalsIgnoreCase("Bank")){


        }
    }

    private void checkBbpsRewardEligibility(RewardEventRequest rewardEventRequest,
        RewardEventResponse rewardEventResponse) {
        if (rewardEventRequest.getModuleType().equalsIgnoreCase("BBPS")) {

            if ( propertiesConfig.getEventType().contains(rewardEventRequest.getEventType()) &&
                Double.parseDouble(propertiesConfig.getReferAndRewardBillPaymentAmountCriteriaByCategoryType()) > rewardEventRequest.getTransactionAmount()) {

                rewardEventResponse.setRewardEligible(true);

            }else {

                int totalTransaction = referAndRewardRepository.getTotalNumberOfTransactionByEventTypeAndTransactionSubType(rewardEventRequest.getEventType(),"Bill_Payment")+1;

                if(propertiesConfig.getReferAndRewardBillPaymentTransactionCriteria().contains(totalTransaction)){
                    rewardEventResponse.setRewardEligible(true);
                }
            }
        }
    }
}


