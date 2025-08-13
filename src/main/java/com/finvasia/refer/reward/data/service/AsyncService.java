package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.ModuleNameEnum;
import com.finvasia.common.model.webEngage.WebEngageCreateUserRequest;
import com.finvasia.common.model.webEngage.WebEngageEventRequest;
import com.finvasia.common.utils.WebEngageUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.CustomerEventRequest;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.dto.CustomerTransactionRequest;
import com.finvasia.refer.reward.data.dto.ReferAndRewardResult;
import com.finvasia.refer.reward.data.enums.WebengageRequestFieldEnum;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AsyncService {

    private final ReferAndRewardDataService referAndRewardDataService;
    private final WebEngageUtils webEngageUtils;
    private final PropertiesConfig propertiesConfig;
    private final Converter converter;
    private final DateTimeUtils dateTimeUtils;
    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;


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

    @Async("taskExecutor")
    public void sendEventAndUserAttributeToWebEngage(String criteria, String mobileNumber, String eventName,
            String rewardType, String currency, Date expiryDate, Date createdOn) {

        Map<String, Object> webEngageEventData = new HashMap<>();

        webEngageEventData.put(WebengageRequestFieldEnum.TRIGGER_CRITERIA.getFieldName(), criteria);
        webEngageEventData.put(WebengageRequestFieldEnum.TYPE.getFieldName(), converter.isPointReward(rewardType) ? Constants.StringConstants.BOOST : Constants.StringConstants.CASH_BACK);
        webEngageEventData.put(WebengageRequestFieldEnum.AMOUNT.getFieldName(), currency);
        webEngageEventData.put(WebengageRequestFieldEnum.EXPIRY.getFieldName(), expiryDate != null ? expiryDate : dateTimeUtils.getExpireDateIfNull(createdOn));

        WebEngageEventRequest webEngageEventRequest = WebEngageEventRequest.builder()
                .userId(mobileNumber).eventName(eventName)
                .eventData(webEngageEventData).module(ModuleNameEnum.REFER_AND_REWARD.getValue())
                .build();

        webEngageUtils.sendCreateEventToWebEngageAsync(webEngageEventRequest, propertiesConfig.getWebEngageSqsUrl());

        List<RewardTransactionDetail> allTransactions = rewardTransactionDetailRepository.findByMobileNumber(mobileNumber);

        //Send user attribute to web Engage//
        Map<String, Object> attributes = new HashMap<>();

        Map<String, Long> counts = allTransactions.stream()
                .collect(Collectors.groupingBy(el -> {
                    boolean isPoint = converter.isPointReward(el.getRewardType());
                    boolean isRedeemed = el.isRedeemed();
                    boolean isUnlocked = el.isUnlockRewardStatus();

                    if (isPoint && !isRedeemed && !isUnlocked)
                        return WebengageRequestFieldEnum.BOOSTS_AVAILABLE.getFieldName();
                    if (isPoint && isRedeemed && isUnlocked)
                        return WebengageRequestFieldEnum.BOOSTS_UTILISED.getFieldName();
                    if (!isPoint && !isRedeemed && !isUnlocked)
                        return WebengageRequestFieldEnum.CASHBACK_AVAILABLE.getFieldName();
                    if (!isPoint && isRedeemed && isUnlocked)
                        return WebengageRequestFieldEnum.CASHBACK_UTILISED.getFieldName();
                    return "other";
                }, Collectors.counting()));


        attributes.put(WebengageRequestFieldEnum.REWARD_BOOSTS_AVAILABLE.getFieldName(), counts.getOrDefault(WebengageRequestFieldEnum.BOOSTS_AVAILABLE.getFieldName(), 0L));
        attributes.put(WebengageRequestFieldEnum.REWARD_CASHBACK_AVAILABLE.getFieldName(), counts.getOrDefault(WebengageRequestFieldEnum.BOOSTS_UTILISED.getFieldName(), 0L));
        attributes.put(WebengageRequestFieldEnum.REWARD_CASHBACK_UTILISED.getFieldName(), counts.getOrDefault(WebengageRequestFieldEnum.CASHBACK_AVAILABLE.getFieldName(), 0L));
        attributes.put(WebengageRequestFieldEnum.REWARD_BOOSTS_UTILISED.getFieldName(), counts.getOrDefault(WebengageRequestFieldEnum.CASHBACK_UTILISED.getFieldName(), 0L));

        WebEngageCreateUserRequest webEngageCreateUserRequest = WebEngageCreateUserRequest.builder().userId(mobileNumber).attributes(attributes).build();

        webEngageUtils.sendCreateUserToWebEngageAsync(webEngageCreateUserRequest, propertiesConfig.getWebEngageSqsUrl());
    }
}
