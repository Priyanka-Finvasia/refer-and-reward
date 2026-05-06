package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.enums.RewardTypeEnum;
import com.finvasia.common.enums.WebEngageEventsEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerMasking;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.model.rr.RewardListSummaryDTO;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.ActivationPayload;
import com.finvasia.refer.reward.data.dto.CommonReferAndRewardResponse;
import com.finvasia.refer.reward.data.dto.DashboardResponse;
import com.finvasia.refer.reward.data.dto.DashboardSummary;
import com.finvasia.refer.reward.data.dto.PointActivationRequest;
import com.finvasia.refer.reward.data.dto.ReferRewardDashboardResponse;
import com.finvasia.refer.reward.data.dto.RewardListRequest;
import com.finvasia.refer.reward.data.dto.RewardMessage;
import com.finvasia.refer.reward.data.dto.UnlockRewardResponse;
import com.finvasia.refer.reward.data.dto.DigiGoldResult;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.model.Reward;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.model.WebEngageEvent;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import com.finvasia.refer.reward.data.util.MessageUtility;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class ReferAndRewardDashboardService {

    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;
    private final UserProfile userProfile;
    private final LoggerUtils loggerUtils;
    private final DateTimeUtils dateTimeUtils;

    private final ReferAndRewardDataService referAndRewardDataService;
    private final PropertiesConfig propertiesConfig;
    private final Converter converter;
    private final RewardDigitalGoldService rewardDigitalGoldService;
    private final MessageUtility messageUtility;

    public ReferAndRewardDashboardService(RewardTransactionDetailRepository rewardTransactionDetailRepository, UserProfile userProfile, LoggerUtils loggerUtils, DateTimeUtils dateTimeUtils, ReferAndRewardDataService referAndRewardDataService, PropertiesConfig propertiesConfig, Converter converter, RewardDigitalGoldService rewardDigitalGoldService, MessageUtility messageUtility) {

        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
        this.userProfile = userProfile;
        this.loggerUtils = loggerUtils;
        this.dateTimeUtils = dateTimeUtils;
        this.referAndRewardDataService = referAndRewardDataService;
        this.propertiesConfig = propertiesConfig;
        this.converter = converter;
        this.rewardDigitalGoldService = rewardDigitalGoldService;
        this.messageUtility = messageUtility;
    }

    public DashboardResponse getReferAndRewardList(RewardListRequest rewardListRequest) {

        String mobileNumber = userProfile.getMobileNumber();
        Pageable pageable = PageRequest.of(Integer.parseInt(rewardListRequest.getPageNumber()),Integer.parseInt(rewardListRequest.getPageSize()),Sort.by("id").descending());
        List<String> statuses = List.of("ACTIVE","PROVISIONAL");

        Page<RewardTransactionDetail> page = rewardTransactionDetailRepository.findFilteredRewardTransactions(mobileNumber,statuses,pageable);

        if (page.isEmpty()) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO," No Rewards found : mobile_number: {} ",mobileNumber);
            return new DashboardResponse();
        }
        List<RewardTransactionDetail> transactionDetailList = page.getContent();

        loggerUtils.printLogStatement(LogLevelEnum.INFO,"mobile_number: {}: Reward List size: {}: ",mobileNumber,transactionDetailList.size());

        List<ReferRewardDashboardResponse> referRewardDashboardResponseList = getReferRewardDashBoardResponse(transactionDetailList);

        DashboardSummary dashboardSummary = getDashboardSummary(transactionDetailList);
        return new DashboardResponse(transactionDetailList.size(),dashboardSummary,referRewardDashboardResponseList);
    }

    private DashboardSummary getDashboardSummary(List<RewardTransactionDetail> transactionDetailList) {
        List<Long> transactionIds = transactionDetailList.stream().map(RewardTransactionDetail::getId).filter(Objects::nonNull).toList();
        RewardListSummaryDTO totalBoost = rewardTransactionDetailRepository.findRewardSummary(transactionIds,new Date());
        return new DashboardSummary(totalBoost.getTotalBoost(), totalBoost.getTotalCashback(), totalBoost.getTotalGold());
    }

    private List<ReferRewardDashboardResponse> getReferRewardDashBoardResponse(List<RewardTransactionDetail> transactionDetailList) {

        return transactionDetailList.stream().map(detail -> {
            ReferRewardDashboardResponse response = new ReferRewardDashboardResponse();
            setReferAndRewardDashboardResponse(response,detail);
            updateRewardExpiryDetails(response,detail);
            return response;
        }).toList();
    }

    private void setReferAndRewardDashboardResponse(ReferRewardDashboardResponse referRewardDashboardResponse,RewardTransactionDetail rewardTransactionDetail) {

        ReferAndReward referAndReward = rewardTransactionDetail.getReward();
        referRewardDashboardResponse.setReferRewardsId(rewardTransactionDetail.getId());

        referRewardDashboardResponse.setRewardEventType(referAndReward.getEventType());

        referRewardDashboardResponse.setRewardUnlock(rewardTransactionDetail.isUnlockRewardStatus());

        referRewardDashboardResponse.setCurrencyValue(Objects.requireNonNullElse(rewardTransactionDetail.getDenomination(),BigDecimal.ZERO));

        RewardMessage rewardMessage = StringUtils.hasText(rewardTransactionDetail.getRewardMessageId()) ? messageUtility.getEligibilityMessage(
                rewardTransactionDetail.getRewardMessageId(),
                rewardTransactionDetail.getRewardType())
                : null;

        String revealedMessage = Optional.ofNullable(rewardMessage)
                .map(RewardMessage::getRevealedCardMessage)
                .filter(StringUtils::hasText)
                .orElse("");

        String message = messageUtility.getEligibleMessage(rewardTransactionDetail.getDenomination(), revealedMessage);

        RewardTypeEnum rewardTypeEnum = RewardTypeEnum.from(rewardTransactionDetail.getRewardType());

        referRewardDashboardResponse.setRewardType(rewardTypeEnum.getDisplayName());
        referRewardDashboardResponse.setMessage(message);
    }

    private void updateRewardExpiryDetails(ReferRewardDashboardResponse referRewardDashboardResponse,RewardTransactionDetail rewardTransactionDetail) {
        Date current = new Date();
        Date expiry = rewardTransactionDetail.getExpiryDate() != null ? rewardTransactionDetail.getExpiryDate() : dateTimeUtils.getExpireDateIfNull(rewardTransactionDetail.getCreatedOn());

        long daysLeft = dateTimeUtils.getRemainingDays(current,expiry);

        boolean isExpired = dateTimeUtils.isExpiredRewards(current,expiry);

        referRewardDashboardResponse.setExpired(isExpired);

        referRewardDashboardResponse.setDayToExpire(String.valueOf(daysLeft));

        referRewardDashboardResponse.setExpiryDate(dateTimeUtils.getFormatsDate(expiry));
    }

    @Transactional(noRollbackFor = ValidationException.class)
    public UnlockRewardResponse unlockRewards(String referRewardsId) {
        RewardTransactionDetail rewardTransactionDetail = rewardTransactionDetailRepository.findById(Long.valueOf(referRewardsId)).orElseThrow(() -> new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.NO_REWARD_FOUND));

        RewardMessage rewardMessage = messageUtility.getEligibilityMessage(rewardTransactionDetail.getRewardMessageId(), rewardTransactionDetail.getRewardType());
        String rewardsMessage = messageUtility.getEligibleMessage(rewardTransactionDetail.getDenomination(),rewardMessage.getRevealingMessage());

        Date rewardExpiredDate = Optional.ofNullable(rewardTransactionDetail.getExpiryDate()).orElseGet(() -> dateTimeUtils.getExpireDateIfNull(rewardTransactionDetail.getCreatedOn()));

        if (converter.isGoldReward(rewardTransactionDetail.getRewardType()) &&
                "ACTIVE".equalsIgnoreCase(rewardTransactionDetail.getPointStatus())) {
            return handleGoldRewardUnlock(rewardTransactionDetail, rewardMessage, rewardsMessage);
        }

        boolean isExpiredRewards = dateTimeUtils.isExpiredRewards(new Date(),rewardExpiredDate);
        boolean isRedeemed = !isExpiredRewards;

        boolean isGoldApproved = false;
        boolean isUnlockRewardStatus = StringConstants.UNLOCK_REWARD;
        BigDecimal goldAmount = BigDecimal.ZERO;

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG,"unlockRewardById :: Processing reward ID: {}",rewardTransactionDetail.getId());

        CommonReferAndRewardResponse commonReferAndRewardResponse = activeRewardPoints(rewardTransactionDetail);

        if (Objects.isNull(commonReferAndRewardResponse) || !String.valueOf(commonReferAndRewardResponse.getResponseCode()).equals(StringConstants.HTTP_SUCCESS) || Objects.isNull(commonReferAndRewardResponse.getPayload()) || CollectionUtils.isEmpty(commonReferAndRewardResponse.getPayload().getRewards())) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO,"Refer and reward response is null or no point_status is active {}",userProfile.getMobileNumber());
            throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.UNLOCK_REWARD_FAILURE);

        }

        Reward reward = commonReferAndRewardResponse.getPayload().getRewards().get(0);
        if (Objects.nonNull(reward) && StringUtils.hasText(reward.getPointStatus()) && StringConstants.ACTIVE_POINT_STATUS.equals(reward.getPointStatus())) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO,"User UnlockRewardStatus updated for ID: {}",rewardTransactionDetail.getId());
            int coinsValue = reward.getDenomination().intValue();
            loggerUtils.printLogStatement(LogLevelEnum.INFO,"Unlock Reward message  = {}",rewardsMessage);

            if(converter.isGoldReward(rewardTransactionDetail.getRewardType())){
                DigiGoldResult digiGoldResult = rewardDigitalGoldService.callDigiGold(rewardTransactionDetail,rewardMessage.getMessage());
                isGoldApproved = digiGoldResult.isSuccess();
                goldAmount = digiGoldResult.getGoldAmount();
                if(!isGoldApproved){
                    handleGoldRewardFailure(rewardTransactionDetail, commonReferAndRewardResponse, false, isGoldApproved, false, goldAmount);
                }
            }
            updateActiveRewards(rewardTransactionDetail,commonReferAndRewardResponse,isRedeemed, isGoldApproved, isUnlockRewardStatus, goldAmount);

            sendRewardClaimEvent(rewardTransactionDetail);

            return new UnlockRewardResponse(rewardsMessage, coinsValue);
        }
        loggerUtils.printLogStatement(LogLevelEnum.INFO,"Refer and reward response is null or no point_status is active = {}",commonReferAndRewardResponse);
        throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.UNLOCK_REWARD_FAILURE);
    }

    private CommonReferAndRewardResponse activeRewardPoints(RewardTransactionDetail rewardTransactionDetail) {
        String mobileNumber = rewardTransactionDetail.getReward().getMobileNumber();
        ActivationPayload payload = buildActivationPayload(rewardTransactionDetail);
        return referAndRewardDataService.callVendorApi(payload.getRequest(),mobileNumber,payload.getApiUrl(), new HttpHeaders());
    }

    private ActivationPayload buildActivationPayload(RewardTransactionDetail rewardTransactionDetail) {
        String eventType = rewardTransactionDetail.getReward().getRequestType();
        String mobileNumber = rewardTransactionDetail.getReward().getMobileNumber();
        String randomId = UUID.randomUUID().toString();
        String maskedMobile = LoggerMasking.maskData(mobileNumber);
        String transactionDate = dateTimeUtils.formatDateWithPattern(rewardTransactionDetail.getCreatedOn(), StringConstants.UNLOCK_REWARD_DATE_FORMATTER);

        String apiUrl;
        PointActivationRequest.PointActivationRequestBuilder requestBuilder = PointActivationRequest.builder().requestId(randomId).uniqueCustomerId(mobileNumber).source(StringConstants.ACTIVATION_SOURCE);
        loggerUtils.printLogStatement(LogLevelEnum.INFO,"Request started for mobileNumber {} and eventType {} with requestId: {}",maskedMobile,eventType,randomId);

        switch (eventType) {
            case StringConstants.CUSTOMER_REGISTER:
                apiUrl = propertiesConfig.getReferAndRewardCustomerActivationApiUrl();
                requestBuilder.transactionDate(transactionDate);
                break;

            case StringConstants.TRANSACTION_PROCESS:
                apiUrl = propertiesConfig.getReferAndRewardTransactionActivationApiUrl();
                requestBuilder.transactionDate(transactionDate).transactionId(randomId).originalTransactionId(rewardTransactionDetail.getTransactionId()).offerId(rewardTransactionDetail.getOfferId());
                break;

            default:
                apiUrl = propertiesConfig.getReferAndRewardEventActivationApiUrl();
                requestBuilder.activityDate(transactionDate).activityId(randomId).originalActivityId(rewardTransactionDetail.getActivityId()).offerId(rewardTransactionDetail.getOfferId());
                break;
        }
        return new ActivationPayload(apiUrl,requestBuilder.build());
    }

    private void updateActiveRewards(RewardTransactionDetail rewardTransactionDetail,CommonReferAndRewardResponse commonReferAndRewardResponse,Boolean isRedeemed, Boolean isGoldApproved,
                                     Boolean isUnlockRewardStatus, BigDecimal goldAmount) {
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
                rewardTransactionDetail.setCurrencyValue(reward.getDenomination());
                rewardTransactionDetail.setUnlockRewardStatus(isUnlockRewardStatus);
                rewardTransactionDetail.setRedeemed(isRedeemed);
                rewardTransactionDetail.setGoldApproved(isGoldApproved);
                rewardTransactionDetail.setGoldAmount(goldAmount);
                rewardTransactionDetailRepository.save(rewardTransactionDetail);

                loggerUtils.printLogStatement(LogLevelEnum.INFO,"Data updated successfully for active points for rewardId {}.",rewardTransactionDetail.getId());
            });
        }
    }

    private boolean processUnlockRewardsForGold(RewardTransactionDetail txn) {
        return txn != null
                && "ACTIVE".equalsIgnoreCase(txn.getPointStatus())
                && Boolean.TRUE.equals(txn.isGoldApproved());
    }

    private void handleGoldRewardFailure(RewardTransactionDetail rewardTransactionDetail, CommonReferAndRewardResponse response, boolean isRedeemed, boolean isGoldApproved, boolean isUnlockRewardStatus, BigDecimal goldAmount) {

        updateActiveRewards(rewardTransactionDetail, response, isRedeemed, isGoldApproved, isUnlockRewardStatus, goldAmount);

        loggerUtils.printLogStatement(LogLevelEnum.ERROR, "DigiGold failed for reward ID: {}", rewardTransactionDetail.getId());

        throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.UNLOCK_REWARD_FAILURE);
    }

    private void sendRewardClaimEvent(RewardTransactionDetail rewardTransactionDetail) {
        WebEngageEvent webEngageEvent = WebEngageEvent.builder()
                .criteria(rewardTransactionDetail.getTransactionSubType())
                .mobileNumber(rewardTransactionDetail.getReward().getMobileNumber())
                .expiryDate(rewardTransactionDetail.getExpiryDate())
                .currency(rewardTransactionDetail.getDenomination().toString())
                .rewardAmount(rewardTransactionDetail.getDenomination())
                .eventName(WebEngageEventsEnum.REWARD_CLAIMED.toString())
                .rewardType(rewardTransactionDetail.getRewardType())
                .createdOn(rewardTransactionDetail.getCreatedOn()).build();

        referAndRewardDataService.sendEventAndUserAttributeToWebEngage(webEngageEvent);
    }

    private UnlockRewardResponse handleGoldRewardUnlock(RewardTransactionDetail rewardTransactionDetail, RewardMessage rewardMessage, String rewardsMessage) {

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Processing GOLD reward for txnId: {}", rewardTransactionDetail.getId());

        if (processUnlockRewardsForGold(rewardTransactionDetail)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Gold already approved, unlocking directly for txnId: {}", rewardTransactionDetail.getId());

            rewardTransactionDetailRepository.updateRewardStatusById(rewardTransactionDetail.getId());
            sendRewardClaimEvent(rewardTransactionDetail);

            return new UnlockRewardResponse(rewardsMessage, rewardTransactionDetail.getDenomination().intValue());
        }

        DigiGoldResult digiGoldResult = rewardDigitalGoldService.callDigiGold(rewardTransactionDetail, rewardMessage.getMessage());

        if (!digiGoldResult.isSuccess()) {

            loggerUtils.printLogStatement(LogLevelEnum.ERROR, "DigiGold failed for txnId: {}", rewardTransactionDetail.getId());

            throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.UNLOCK_REWARD_FAILURE);
        }

        rewardTransactionDetail.setGoldApproved(true);
        rewardTransactionDetail.setUnlockRewardStatus(true);
        rewardTransactionDetail.setRedeemed(true);
        rewardTransactionDetail.setGoldAmount(digiGoldResult.getGoldAmount());

        rewardTransactionDetailRepository.save(rewardTransactionDetail);

        sendRewardClaimEvent(rewardTransactionDetail);

        return new UnlockRewardResponse(rewardsMessage, rewardTransactionDetail.getDenomination().intValue());
    }

}