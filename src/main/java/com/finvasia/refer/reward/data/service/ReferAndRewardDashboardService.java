package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.enums.ModuleNameEnum;
import com.finvasia.common.enums.WebEngageEventsEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerMasking;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.model.webEngage.WebEngageCreateUserRequest;
import com.finvasia.common.model.webEngage.WebEngageEventRequest;
import com.finvasia.common.utils.WebEngageUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.model.rr.ReferAndRewardSummary;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.ActivationPayload;
import com.finvasia.refer.reward.data.dto.CommonReferAndRewardResponse;
import com.finvasia.refer.reward.data.dto.PointActivationRequest;
import com.finvasia.refer.reward.data.dto.DashboardResponse;
import com.finvasia.refer.reward.data.dto.DashboardSummary;
import com.finvasia.refer.reward.data.dto.ReferRewardDashboardResponse;
import com.finvasia.refer.reward.data.dto.RewardListRequest;
import com.finvasia.refer.reward.data.dto.UnlockRewardResponse;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.model.Reward;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.CommonUtils;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.DateTimeUtils;

import java.math.BigDecimal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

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
    private final CommonUtils commonUtils;

    public ReferAndRewardDashboardService(ReferAndRewardRepository referAndRewardRepository,
            RewardTransactionDetailRepository rewardTransactionDetailRepository, UserProfile userProfile,
            LoggerUtils loggerUtils,
            DateTimeUtils dateTimeUtils, @Qualifier("referAndRewardData") Map<String, Object> referAndRewardData,
            ReferAndRewardDataService referAndRewardDataService, PropertiesConfig propertiesConfig,
            Converter converter, CommonUtils commonUtils) {
        this.referAndRewardRepository = referAndRewardRepository;
        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
        this.userProfile = userProfile;
        this.loggerUtils = loggerUtils;
        this.dateTimeUtils = dateTimeUtils;

        this.referAndRewardData = referAndRewardData;
        this.referAndRewardDataService = referAndRewardDataService;
        this.propertiesConfig = propertiesConfig;
        this.converter = converter;
        this.commonUtils = commonUtils;
    }

    public DashboardResponse getReferAndRewardList(RewardListRequest rewardListRequest) {

        String mobileNumber = userProfile.getMobileNumber();

        List<ReferAndReward> rewardsList = referAndRewardRepository.findByMobileNumber(mobileNumber);

        if (CollectionUtils.isEmpty(rewardsList)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, " No Rewards found : mobile_number: {} ", mobileNumber);

            return new DashboardResponse(null, Collections.emptyList());
        }

        DashboardSummary dashboardSummary = getDashboardSummary(rewardsList);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "mobile_number: {}: Reward List size: {}: ", mobileNumber, rewardsList.size());

        List<ReferRewardDashboardResponse> referRewardDashboardResponseList = getReferRewardDashBoardResponse(rewardsList);

        if (CollectionUtils.isEmpty(referRewardDashboardResponseList)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, " No Rewards found : mobile_number: {} ", mobileNumber);

            return new DashboardResponse(dashboardSummary, referRewardDashboardResponseList);
        }

        int start = Integer.parseInt(rewardListRequest.getPageNumber()) * Integer.parseInt(rewardListRequest.getPageSize());
        int end = Math.min(start + Integer.parseInt(rewardListRequest.getPageSize()), referRewardDashboardResponseList.size());

        List<ReferRewardDashboardResponse> rewardDashboardResponseList = referRewardDashboardResponseList.subList(start, end).stream().sorted(Comparator.comparing(ReferRewardDashboardResponse::getReferRewardsId).reversed()).toList();

        return new DashboardResponse(dashboardSummary, rewardDashboardResponseList);
    }

    private List<ReferRewardDashboardResponse> getReferRewardDashBoardResponse(List<ReferAndReward> rewardsList) {
        List<ReferRewardDashboardResponse> referRewardDashboardResponseList = new ArrayList<>();

        for (ReferAndReward referAndReward : rewardsList) {
            List<RewardTransactionDetail> transactionDetailList = referAndReward.getTransactionDetailList();

            if (CollectionUtils.isEmpty(transactionDetailList)) {
                continue;
            }

            transactionDetailList.stream().filter(detail -> !detail.isEligibleForRetry()).forEach(detail -> {
                ReferRewardDashboardResponse response = new ReferRewardDashboardResponse();
                setReferAndRewardDashboardResponse(response, referAndReward, detail, referAndRewardData);
                updateRewardExpiryDetails(response, detail);
                referRewardDashboardResponseList.add(response);
            });
        }
        return referRewardDashboardResponseList;
    }

    private void setReferAndRewardDashboardResponse(ReferRewardDashboardResponse referRewardDashboardResponse,
            ReferAndReward referAndReward,
            RewardTransactionDetail rewardTransactionDetail, Map<String, Object> rewardMessageDetailsMap) {

        referRewardDashboardResponse.setReferRewardsId(rewardTransactionDetail.getId());

        referRewardDashboardResponse.setRewardEventType(referAndReward.getEventType());

        referRewardDashboardResponse.setRewardUnlock(rewardTransactionDetail.isUnlockRewardStatus());

        referRewardDashboardResponse.setCurrencyValue(Objects.requireNonNullElse(rewardTransactionDetail.getCurrencyValue(), BigDecimal.ZERO));

        if (isPointReward(rewardTransactionDetail.getRewardType())) {

            referRewardDashboardResponse.setRewardType(StringConstants.BOOST);

            referRewardDashboardResponse.setMessage((String) rewardMessageDetailsMap.get("boostMessage"));

        } else {
            referRewardDashboardResponse.setRewardType(StringConstants.CASH_BACK);

            referRewardDashboardResponse.setMessage((String) rewardMessageDetailsMap.get("cashBackMessage"));
        }
    }

    private DashboardSummary getDashboardSummary(List<ReferAndReward> referAndRewards) {

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Dashboard Summary: start");

        List<ReferAndRewardSummary> referAndRewardSummaries = rewardTransactionDetailRepository.findByRewardInAndIsUnlockRewardStatusTrueAndIsRedeemedTrueAndIsEligibleForRetryFalse(referAndRewards);

        if (CollectionUtils.isEmpty(referAndRewardSummaries)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Summary Found by mobile_number : {} ", userProfile.getMobileNumber());

            return new DashboardSummary(BigDecimal.ZERO, BigDecimal.ZERO);

        }

        Map<String, BigDecimal> referAndRewardSummaryMap = referAndRewardSummaries.stream()

                .filter(summary -> summary.getCurrencyValue() != null).collect(Collectors.groupingBy(summary -> {

                            var isPoint = isPointReward(summary.getRewardType());

                            return isPoint ? StringConstants.BOOST : StringConstants.CASH_BACK;

                        }, Collectors.reducing(BigDecimal.ZERO, summary -> {

                                    BigDecimal value = summary.getCurrencyValue();

                                    return StringConstants.BURN.equalsIgnoreCase(summary.getTransactionType()) ? value.negate() : value;
                                }, BigDecimal::add
                        )
                ));
        BigDecimal unlockedBoost = referAndRewardSummaryMap.getOrDefault(StringConstants.BOOST, BigDecimal.ZERO);

        BigDecimal cashback = referAndRewardSummaryMap.getOrDefault(StringConstants.CASH_BACK, BigDecimal.ZERO);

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

        if (commonReferAndRewardResponse == null
                || !String.valueOf(commonReferAndRewardResponse.getResponseCode()).equals(Constants.StringConstants.HTTP_SUCCESS)
                || commonReferAndRewardResponse.getPayload() == null || commonReferAndRewardResponse.getPayload().getRewards().isEmpty()) {
            unlockRewardResponse.setMessage(StringConstants.REWARD_LIST_EMPTY);
            return unlockRewardResponse;
        }

        Reward reward = commonReferAndRewardResponse.getPayload().getRewards().get(0);
        updateActiveRewards(rewardTransactionDetail, commonReferAndRewardResponse, isRedeemed);

        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "User UnlockRewardStatus updated for ID: {}", rewardTransactionDetail.getId());

        int coinsValue = reward.getDenomination().intValue();
        String rewardsMessage = StringConstants.SUCESS_REWARDS_MESSAGE.replace("{coins}", String.valueOf(coinsValue));
        unlockRewardResponse.setMessage(rewardsMessage);
        unlockRewardResponse.setCoinsValue(coinsValue);

        //Send Event to web engage//
        commonUtils.sendEventAndUserAttributeToWebEngage(rewardTransactionDetail.getTransactionSubType(), rewardTransactionDetail.getReward().getMobileNumber(), WebEngageEventsEnum.REWARD_CLAIMED.toString(), rewardTransactionDetail);

        return unlockRewardResponse;
    }

    private CommonReferAndRewardResponse activeRewardPoints(RewardTransactionDetail rewardTransactionDetail) {
        String mobileNumber = rewardTransactionDetail.getReward().getMobileNumber();
        ActivationPayload payload = buildActivationPayload(rewardTransactionDetail);

        return referAndRewardDataService.makeApiCall(payload.getRequest(), mobileNumber, payload.getApiUrl());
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

}
