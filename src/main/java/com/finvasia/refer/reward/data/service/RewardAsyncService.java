package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.ModuleNameEnum;
import com.finvasia.common.model.webEngage.WebEngageCreateUserRequest;
import com.finvasia.common.model.webEngage.WebEngageEventRequest;
import com.finvasia.common.utils.WebEngageUtils;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.enums.WebengageRequestFieldEnum;
import com.finvasia.refer.reward.data.model.WebEngageEvent;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RewardAsyncService {
    @Lazy
    private final ReferAndRewardDataService referAndRewardDataService;
    private final WebEngageUtils webEngageUtils;
    private final PropertiesConfig propertiesConfig;
    private final Converter converter;
    private final DateTimeUtils dateTimeUtils;
    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;


    @Async("taskExecutor")
    public void processCustomerAsync(
            CustomerReferAndRewardRequest customerReferAndRewardRequest) {
        referAndRewardDataService.processCustomerRequest(customerReferAndRewardRequest);
    }

    @Async("taskExecutor")
    public void sendEventAndUserAttributeToWebEngage(WebEngageEvent webEngageEvent) {

        Map<String, Object> webEngageEventData = new HashMap<>();

        webEngageEventData.put(WebengageRequestFieldEnum.TRIGGER_CRITERIA.getFieldName(), webEngageEvent.getCriteria());
        webEngageEventData.put(WebengageRequestFieldEnum.TYPE.getFieldName(),
                converter.isPointReward(webEngageEvent.getRewardType()) ? Constants.StringConstants.BOOST : Constants.StringConstants.CASH_BACK);
        webEngageEventData.put(WebengageRequestFieldEnum.AMOUNT.getFieldName(), webEngageEvent.getRewardAmount());
        webEngageEventData.put(WebengageRequestFieldEnum.EXPIRY.getFieldName(), webEngageEvent.getExpiryDate() != null ? webEngageEvent.getExpiryDate() : dateTimeUtils.getExpireDateIfNull(webEngageEvent.getCreatedOn()));

        WebEngageEventRequest webEngageEventRequest = WebEngageEventRequest.builder()
                .userId(webEngageEvent.getMobileNumber()).eventName(webEngageEvent.getEventName())
                .eventData(webEngageEventData).module(ModuleNameEnum.REFER_AND_REWARD.getValue())
                .build();

        webEngageUtils.sendCreateEventToWebEngageAsync(webEngageEventRequest, propertiesConfig.getWebEngageSqsUrl());

        List<RewardTransactionDetail> allTransactions = rewardTransactionDetailRepository.findByMobileNumber(webEngageEvent.getMobileNumber());

        //Send user attribute to web Engage//
        Map<String, Object> attributes = new HashMap<>();

        BigDecimal boostAvailable = totalCurrencyValue(allTransactions, false, false, true);
        BigDecimal boostUtilised = totalCurrencyValue(allTransactions, true, true, true);
        BigDecimal cashAvailable = totalCurrencyValue(allTransactions, false, false, false);
        BigDecimal cashUtilised = totalCurrencyValue(allTransactions, true, true, false);

        attributes.put(WebengageRequestFieldEnum.REWARD_BOOSTS_AVAILABLE.getFieldName(), boostAvailable);
        attributes.put(WebengageRequestFieldEnum.REWARD_CASHBACK_AVAILABLE.getFieldName(), cashAvailable);
        attributes.put(WebengageRequestFieldEnum.REWARD_CASHBACK_UTILISED.getFieldName(), cashUtilised);
        attributes.put(WebengageRequestFieldEnum.REWARD_BOOSTS_UTILISED.getFieldName(), boostUtilised);

        WebEngageCreateUserRequest webEngageCreateUserRequest = WebEngageCreateUserRequest.builder().userId(webEngageEvent.getMobileNumber()).attributes(attributes).build();

        webEngageUtils.sendCreateUserToWebEngageAsync(webEngageCreateUserRequest, propertiesConfig.getWebEngageSqsUrl());
    }

    private BigDecimal totalCurrencyValue(List<RewardTransactionDetail> transactions,
            boolean isRedeemed,
            boolean isUnlockRewardStatus,
            boolean isPointReward) {
        return transactions.stream()
                .filter(el -> el.isRedeemed() == isRedeemed)
                .filter(el -> el.isUnlockRewardStatus() == isUnlockRewardStatus)
                .filter(el -> converter.isPointReward(el.getRewardType()) == isPointReward)
                .map(el -> el.getCurrencyValue() != null ? el.getCurrencyValue() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
