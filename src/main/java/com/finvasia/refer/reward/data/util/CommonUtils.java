package com.finvasia.refer.reward.data.util;

import com.finvasia.common.enums.ModuleNameEnum;
import com.finvasia.common.model.webEngage.WebEngageCreateUserRequest;
import com.finvasia.common.model.webEngage.WebEngageEventRequest;
import com.finvasia.common.utils.WebEngageUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.enums.WebengageRequestDataFieldEnum;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class CommonUtils {

    private final WebEngageUtils webEngageUtils;
    private final Converter converter;
    private final DateTimeUtils dateTimeUtils;
    private final PropertiesConfig propertiesConfig;
    private final ReferAndRewardRepository referAndRewardRepository;

    public CommonUtils(WebEngageUtils webEngageUtils, Converter converter, DateTimeUtils dateTimeUtils,
            PropertiesConfig propertiesConfig, ReferAndRewardRepository referAndRewardRepository) {
        this.webEngageUtils = webEngageUtils;
        this.converter = converter;
        this.dateTimeUtils = dateTimeUtils;
        this.propertiesConfig = propertiesConfig;
        this.referAndRewardRepository = referAndRewardRepository;
    }

    public void sendEventAndUserAttributeToWebEngage(String criteria, String mobileNumber, String eventName,
            RewardTransactionDetail rewardTransactionDetail) {

        Map<String, Object> webEngageEventData = new HashMap<>();

        webEngageEventData.put(WebengageRequestDataFieldEnum.TRIGGER_CRITERIA.getFieldName(), criteria);
        webEngageEventData.put(WebengageRequestDataFieldEnum.TYPE.getFieldName(), converter.isPointReward(rewardTransactionDetail.getRewardType()) ? Constants.StringConstants.BOOST : Constants.StringConstants.CASH_BACK);
        webEngageEventData.put(WebengageRequestDataFieldEnum.AMOUNT.getFieldName(), rewardTransactionDetail.getCurrency());
        webEngageEventData.put(WebengageRequestDataFieldEnum.EXPIRY.getFieldName(), rewardTransactionDetail.getExpiryDate() != null ? rewardTransactionDetail.getExpiryDate() : dateTimeUtils.getExpireDateIfNull(rewardTransactionDetail.getCreatedOn()));

        WebEngageEventRequest webEngageEventRequest = WebEngageEventRequest.builder()
                .userId(mobileNumber).eventName(eventName)
                .eventData(webEngageEventData).module(ModuleNameEnum.REFER_AND_REWARD.getValue())
                .build();

        webEngageUtils.sendCreateEventToWebEngageAsync(webEngageEventRequest, propertiesConfig.getWebEngageSqsUrl());

        List<ReferAndReward> rewardsList = referAndRewardRepository.findByMobileNumber(mobileNumber);

        List<RewardTransactionDetail> allTransactions = rewardsList.stream()
                .flatMap(r -> r.getTransactionDetailList().stream())
                .toList();

        //Send user attribute to web Engage//
        Map<String, Object> attributes = new HashMap<>();

        long bootAvailable = allTransactions.stream()
                .filter(el -> !el.isRedeemed() && !el.isUnlockRewardStatus() && converter.isPointReward(el.getRewardType()))
                .count();

        long bootUtilised = allTransactions.stream()
                .filter(el -> el.isRedeemed() && el.isUnlockRewardStatus() && converter.isPointReward(el.getRewardType()))
                .count();

        long cashAvailable = allTransactions.stream()
                .filter(el -> !el.isRedeemed() && !el.isUnlockRewardStatus() && !converter.isPointReward(el.getRewardType()))
                .count();

        long cashUtilised = allTransactions.stream()
                .filter(el -> el.isRedeemed() && el.isUnlockRewardStatus() && !converter.isPointReward(el.getRewardType()))
                .count();

        attributes.put(WebengageRequestDataFieldEnum.REWARD_BOOSTS_AVAILABLE.getFieldName(), bootAvailable);
        attributes.put(WebengageRequestDataFieldEnum.REWARD_CASHBACK_AVAILABLE.getFieldName(), cashAvailable);
        attributes.put(WebengageRequestDataFieldEnum.REWARD_CASHBACK_UTILISED.getFieldName(), cashUtilised);
        attributes.put(WebengageRequestDataFieldEnum.REWARD_BOOSTS_UTILISED.getFieldName(), bootUtilised);

        WebEngageCreateUserRequest webEngageCreateUserRequest = WebEngageCreateUserRequest.builder().userId(mobileNumber).attributes(attributes).build();

        webEngageUtils.sendCreateUserToWebEngageAsync(webEngageCreateUserRequest, propertiesConfig.getWebEngageSqsUrl());
    }

}
