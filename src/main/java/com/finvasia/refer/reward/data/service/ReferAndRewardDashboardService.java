package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.enums.WebEngageEventsEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerMasking;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.model.rr.RewardTransactionCount;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.ActivationPayload;
import com.finvasia.refer.reward.data.dto.CommonReferAndRewardResponse;
import com.finvasia.refer.reward.data.dto.DashboardResponse;
import com.finvasia.refer.reward.data.dto.DashboardSummary;
import com.finvasia.refer.reward.data.dto.PointActivationRequest;
import com.finvasia.refer.reward.data.dto.ReferRewardDashboardResponse;
import com.finvasia.refer.reward.data.dto.RewardListRequest;
import com.finvasia.refer.reward.data.dto.UnlockRewardResponse;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.model.Reward;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.model.WebEngageEvent;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class ReferAndRewardDashboardService {

    private final ReferAndRewardRepository referAndRewardRepository;
    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;
    private final UserProfile userProfile;
    private final LoggerUtils loggerUtils;
    private final DateTimeUtils dateTimeUtils;
    private Map<String, Object> referAndRewardData;
    private final ReferAndRewardDataService referAndRewardDataService;
    private final PropertiesConfig propertiesConfig;
    private final Converter converter;
    private final RewardAsyncService rewardAsyncService;
    private final Map<String, Object> referAndRewardMessage;
    ;

    public ReferAndRewardDashboardService(ReferAndRewardRepository referAndRewardRepository,
            RewardTransactionDetailRepository rewardTransactionDetailRepository, UserProfile userProfile,
            LoggerUtils loggerUtils,
            DateTimeUtils dateTimeUtils, @Qualifier("referAndRewardData") Map<String, Object> referAndRewardData,
            ReferAndRewardDataService referAndRewardDataService, PropertiesConfig propertiesConfig,
            Converter converter, @Lazy RewardAsyncService rewardAsyncService,
            Map<String, Object> referAndRewardMessage) {
        this.referAndRewardRepository = referAndRewardRepository;
        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
        this.userProfile = userProfile;
        this.loggerUtils = loggerUtils;
        this.dateTimeUtils = dateTimeUtils;

        this.referAndRewardData = referAndRewardData;
        this.referAndRewardDataService = referAndRewardDataService;
        this.propertiesConfig = propertiesConfig;
        this.converter = converter;
        this.rewardAsyncService = rewardAsyncService;
        this.referAndRewardMessage = referAndRewardMessage;
    }

    public DashboardResponse getReferAndRewardList(RewardListRequest rewardListRequest) {

        String mobileNumber = userProfile.getMobileNumber();

        List<ReferAndReward> rewardsList = referAndRewardRepository.findByMobileNumber(mobileNumber);

        RewardTransactionCount rewardTransactionCount = rewardTransactionDetailRepository.countTotalRecordAndPointAndCashBack(rewardsList);

        if (CollectionUtils.isEmpty(rewardsList)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, " No Rewards found : mobile_number: {} ", mobileNumber);

            return new DashboardResponse(0, null, Collections.emptyList());
        }


        Pageable pageable = PageRequest.of(Integer.parseInt(rewardListRequest.getPageNumber()), Integer.parseInt(rewardListRequest.getPageSize()), Sort.by("id").descending());

        List<RewardTransactionDetail> transactionDetailList = rewardTransactionDetailRepository.findFilteredRewardTransactions(rewardsList, pageable);

        DashboardSummary dashboardSummary = getDashboardSummary(transactionDetailList, rewardTransactionCount);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "mobile_number: {}: Reward List size: {}: ", mobileNumber, rewardsList.size());

        List<ReferRewardDashboardResponse> referRewardDashboardResponseList = getReferRewardDashBoardResponse(transactionDetailList);

        if (CollectionUtils.isEmpty(referRewardDashboardResponseList)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, " No Rewards found : mobile_number: {} ", mobileNumber);

            return new DashboardResponse(rewardTransactionCount.getTotalCount(), dashboardSummary, referRewardDashboardResponseList);
        }

        return new DashboardResponse(rewardTransactionCount.getTotalCount(), dashboardSummary, referRewardDashboardResponseList);
    }

    private List<ReferRewardDashboardResponse> getReferRewardDashBoardResponse(
            List<RewardTransactionDetail> transactionDetailList) {

        List<ReferRewardDashboardResponse> referRewardDashboardResponseList = new ArrayList<>();


        if (!CollectionUtils.isEmpty(transactionDetailList)) {

            transactionDetailList.stream().filter(detail -> !detail.isEligibleForRetry()).forEach(detail -> {
                ReferRewardDashboardResponse response = new ReferRewardDashboardResponse();
                setReferAndRewardDashboardResponse(response, detail);
                updateRewardExpiryDetails(response, detail);
                referRewardDashboardResponseList.add(response);
            });

            return referRewardDashboardResponseList;
        }
        return Collections.emptyList();

    }

    private void setReferAndRewardDashboardResponse(ReferRewardDashboardResponse referRewardDashboardResponse,
            RewardTransactionDetail rewardTransactionDetail) {

        ReferAndReward referAndReward = rewardTransactionDetail.getReward();
        referRewardDashboardResponse.setReferRewardsId(rewardTransactionDetail.getId());

        referRewardDashboardResponse.setRewardEventType(referAndReward.getEventType());

        referRewardDashboardResponse.setRewardUnlock(rewardTransactionDetail.isUnlockRewardStatus());

        referRewardDashboardResponse.setCurrencyValue(Objects.requireNonNullElse(rewardTransactionDetail.getCurrencyValue(), BigDecimal.ZERO));

        String message = getEligibleMessage(rewardTransactionDetail);

        if (isPointReward(rewardTransactionDetail.getRewardType())) {

            referRewardDashboardResponse.setRewardType(StringConstants.BOOST);

            referRewardDashboardResponse.setMessage(message);

        } else {
            referRewardDashboardResponse.setRewardType(StringConstants.CASH_BACK);

            referRewardDashboardResponse.setMessage(message);
        }
    }

    private DashboardSummary getDashboardSummary(List<RewardTransactionDetail> referAndRewardSummaries,
            RewardTransactionCount rewardTransactionCount) {

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Dashboard Summary: start");


        if (CollectionUtils.isEmpty(referAndRewardSummaries)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Summary Found by mobile_number : {} ", userProfile.getMobileNumber());

            return new DashboardSummary(rewardTransactionCount.getTotalPoint(), rewardTransactionCount.getTotalCashBack());

        }

        BigDecimal unlockedBoost = rewardTransactionCount.getTotalPoint();

        BigDecimal cashback = rewardTransactionCount.getTotalCashBack();

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "unlockedBoost: {} | cashback: {}", unlockedBoost, cashback);

        return new DashboardSummary(unlockedBoost, cashback);
    }

    private boolean isPointReward(String rewardType) {
        return !StringUtils.hasText(rewardType) || StringConstants.POINT.equalsIgnoreCase(rewardType);
    }

    private void updateRewardExpiryDetails(ReferRewardDashboardResponse referRewardDashboardResponse,
            RewardTransactionDetail rewardTransactionDetail) {
        Date current = new Date();
        Date expiry = rewardTransactionDetail.getExpiryDate() != null ? rewardTransactionDetail.getExpiryDate() : dateTimeUtils.getExpireDateIfNull(rewardTransactionDetail.getCreatedOn());

        long daysLeft = dateTimeUtils.getRemainingDays(current, expiry);

        boolean isExpired = dateTimeUtils.isExpiredRewards(current, expiry);

        referRewardDashboardResponse.setExpired(isExpired);

        referRewardDashboardResponse.setDayToExpire(String.valueOf(daysLeft));

        referRewardDashboardResponse.setExpiryDate(dateTimeUtils.getFormatsDate(expiry));
    }

    @Transactional
    public UnlockRewardResponse unlockRewards(String referRewardsId) {
        UnlockRewardResponse unlockRewardResponse = new UnlockRewardResponse();

        RewardTransactionDetail rewardTransactionDetail = rewardTransactionDetailRepository.findById(Long.valueOf(referRewardsId)).orElseThrow(() -> new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.NO_REWARD_FOUND));

        Date rewardExpiredDate = Optional.ofNullable(rewardTransactionDetail.getExpiryDate())
                .orElseGet(() -> dateTimeUtils.getExpireDateIfNull(rewardTransactionDetail.getCreatedOn()));

        boolean isExpiredRewards = dateTimeUtils.isExpiredRewards(new Date(), rewardExpiredDate);
        boolean isRedeemed = !isExpiredRewards;

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "unlockRewardById :: Processing reward ID: {}", rewardTransactionDetail.getId());

        CommonReferAndRewardResponse commonReferAndRewardResponse = activeRewardPoints(rewardTransactionDetail);

        if (Objects.isNull(commonReferAndRewardResponse)
                || !String.valueOf(commonReferAndRewardResponse.getResponseCode())
                .equals(Constants.StringConstants.HTTP_SUCCESS)
                || Objects.isNull(commonReferAndRewardResponse.getPayload())
                || CollectionUtils.isEmpty(commonReferAndRewardResponse.getPayload().getRewards())) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Refer and reward response is null or no point_status is active = {}", commonReferAndRewardResponse);
            throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR);

        }

        Reward reward = commonReferAndRewardResponse.getPayload().getRewards().get(0);
        if (Objects.nonNull(reward) && StringUtils.hasText(reward.getPointStatus()) && StringConstants.ACTIVE_POINT_STATUS.equals(reward.getPointStatus())) {
            updateActiveRewards(rewardTransactionDetail, commonReferAndRewardResponse, isRedeemed);

            loggerUtils.printLogStatement(LogLevelEnum.INFO,
                    "User UnlockRewardStatus updated for ID: {}", rewardTransactionDetail.getId());

            int coinsValue = reward.getDenomination().intValue();
            String rewardsMessage = StringConstants.SUCCESS_REWARDS_MESSAGE.replace("{coins}", String.valueOf(coinsValue));
            unlockRewardResponse.setMessage(rewardsMessage);
            unlockRewardResponse.setCoinsValue(coinsValue);


            WebEngageEvent webEngageEvent = WebEngageEvent.builder().
                    criteria(rewardTransactionDetail.getTransactionSubType())
                    .mobileNumber(rewardTransactionDetail.getReward().getMobileNumber())
                    .expiryDate(rewardTransactionDetail.getExpiryDate())
                    .currency(rewardTransactionDetail.getCurrency())
                    .rewardAmount(rewardTransactionDetail.getCurrencyValue())
                    .eventName(WebEngageEventsEnum.REWARD_CLAIMED.toString())
                    .rewardType(rewardTransactionDetail.getRewardType())
                    .createdOn(rewardTransactionDetail.getCreatedOn())
                    .build();

            //Send Event to web engage//
            rewardAsyncService.sendEventAndUserAttributeToWebEngage(webEngageEvent);

            return unlockRewardResponse;
        }
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Refer and reward response is null or no point_status is active = {}", commonReferAndRewardResponse);
        throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR);
    }

    private CommonReferAndRewardResponse activeRewardPoints(RewardTransactionDetail rewardTransactionDetail) {
        String mobileNumber = rewardTransactionDetail.getReward().getMobileNumber();
        ActivationPayload payload = buildActivationPayload(rewardTransactionDetail);

        return referAndRewardDataService.callVendorApi(payload.getRequest(), mobileNumber, payload.getApiUrl());
    }

    private ActivationPayload buildActivationPayload(RewardTransactionDetail rewardTransactionDetail) {
        String eventType = rewardTransactionDetail.getReward().getRequestType();
        String mobileNumber = rewardTransactionDetail.getReward().getMobileNumber();
        String randomId = UUID.randomUUID().toString();
        String maskedMobile = LoggerMasking.maskData(mobileNumber);
        String transactionDate = dateTimeUtils.formatDateWithPattern(
                rewardTransactionDetail.getCreatedOn(),
                Constants.StringConstants.UNLOCK_REWARD_DATE_FORMATTER);

        String apiUrl;
        PointActivationRequest.PointActivationRequestBuilder requestBuilder = PointActivationRequest.builder()
                .requestId(randomId)
                .uniqueCustomerId(mobileNumber)
                .source(StringConstants.ACTIVATION_SOURCE);
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Request started for mobileNumber {} and eventType {} with requestId: {}", maskedMobile, eventType, randomId);

        switch (eventType) {
            case StringConstants.CUSTOMER_REGISTER:
                apiUrl = propertiesConfig.getReferAndRewardCustomerActivationApiUrl();
                requestBuilder.transactionDate(transactionDate);
                break;

            case StringConstants.TRANSACTION_PROCESS:
                apiUrl = propertiesConfig.getReferAndRewardTransactionActivationApiUrl();
                requestBuilder.transactionDate(transactionDate)
                        .transactionId(randomId)
                        .originalTransactionId(rewardTransactionDetail.getTransactionId())
                        .offerId(rewardTransactionDetail.getOfferId());
                break;

            default:
                apiUrl = propertiesConfig.getReferAndRewardEventActivationApiUrl();
                requestBuilder.activityDate(transactionDate)
                        .activityId(randomId)
                        .originalActivityId(rewardTransactionDetail.getActivityId())
                        .offerId(rewardTransactionDetail.getOfferId());
                break;
        }

        return new ActivationPayload(apiUrl, requestBuilder.build());
    }

    private void updateActiveRewards(RewardTransactionDetail rewardTransactionDetail,
            CommonReferAndRewardResponse commonReferAndRewardResponse, Boolean isRedeemed) {
        List<Reward> rewardList = commonReferAndRewardResponse.getPayload().getRewards();
        if (!CollectionUtils.isEmpty(rewardList)) {
            rewardList.forEach(reward -> {
                rewardTransactionDetail.setDenomination(reward.getDenomination());
                rewardTransactionDetail.setAccrualDate(converter.convertRewardReferDate(reward.getAccrualDate()));
                rewardTransactionDetail.setExpiryDate(converter.convertRewardReferDate(reward.getExpiryDate()));
                rewardTransactionDetail.setPointStatus(reward.getPointStatus());
                rewardTransactionDetail.setOfferId(reward.getOfferId());
                rewardTransactionDetail.setRewardType(reward.getKind());
                rewardTransactionDetail.setCurrency(reward.getCurrency());
                rewardTransactionDetail.setCurrencyValue(reward.getCurrencyValue());
                rewardTransactionDetail.setUnlockRewardStatus(StringConstants.UNLOCK_REWARD);
                rewardTransactionDetail.setRedeemed(isRedeemed);
                rewardTransactionDetailRepository.save(rewardTransactionDetail);

                loggerUtils.printLogStatement(LogLevelEnum.INFO, "Data updated successfully for active points for rewardId {}.", rewardTransactionDetail.getId());
            });
        }

    }

    private String getEligibleMessage(RewardTransactionDetail rewardTransactionDetail) {
        String transactionSubType;
        String eventType = rewardTransactionDetail.getReward().getEventType();
        if (Objects.nonNull(rewardTransactionDetail) && Objects.nonNull(rewardTransactionDetail.getRewardMessageId()) && (rewardTransactionDetail.getPointStatus().equals(StringConstants.PROVISIONAL_POINT_STATUS) || rewardTransactionDetail.getPointStatus().equals(StringConstants.ACTIVE_POINT_STATUS))) {
            transactionSubType = rewardTransactionDetail.getRewardMessageId().equals("1") ? rewardTransactionDetail.getRewardMessageId() + "st" : rewardTransactionDetail.getRewardMessageId() + "th";
        } else {
            transactionSubType = rewardTransactionDetail.getTransactionSubType();
        }
        Map<String, Object> rewardMessageMap = (Map<String, Object>) referAndRewardMessage.get("reward_message");
        if (!CollectionUtils.isEmpty(rewardMessageMap)) {

            Map<String, Object> checkEligiblityMessageMap = (Map<String, Object>) rewardMessageMap.get(eventType);
            if (!CollectionUtils.isEmpty(checkEligiblityMessageMap)) {

                Map<String, Object> categoriesMap = (Map<String, Object>) checkEligiblityMessageMap.get(transactionSubType);
                if (!CollectionUtils.isEmpty(categoriesMap)) {
                    if (!CollectionUtils.isEmpty(categoriesMap)) {
                        String message;
                        if (rewardTransactionDetail.isUnlockRewardStatus() && rewardTransactionDetail.isRedeemed()) {
                            message = categoriesMap.get(StringConstants.REVELED_CARD_MESSAGE).toString();
                        } else {
                            message = categoriesMap.get("revelingMessage").toString();
                        }

                        message = message.contains(StringConstants.AMOUNT_KEY)
                                ? message.replace(StringConstants.AMOUNT_KEY, categoriesMap.get("amount").toString())
                                : message.contains(StringConstants.COIN_KEY)
                                ? message.replace(StringConstants.COIN_KEY, Objects.nonNull(rewardTransactionDetail.getCurrencyValue()) ?
                                rewardTransactionDetail.getCurrencyValue().toString() : BigDecimal.ZERO.toString())
                                : message;
                        return message;

                    }
                }
            }
        }
        return null;
    }

}
