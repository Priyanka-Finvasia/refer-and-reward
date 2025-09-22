package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.enums.RewardEventsEnum;
import com.finvasia.common.enums.WebEngageEventsEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.AmazonS3Utils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.model.rr.MonthlyUpiTransactionStats;
import com.finvasia.nbdb.model.rr.RewardTransactionSummary;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.constants.Constants.TriggerCriteriaConstants;
import com.finvasia.refer.reward.data.dto.MonthlyUpiRewardStats;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;
import com.finvasia.refer.reward.data.model.WebEngageEvent;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import com.google.gson.Gson;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static com.finvasia.refer.reward.data.constants.Constants.StringConstants.ADDITION_OF_RUPAY_CC;
import static com.finvasia.refer.reward.data.constants.Constants.StringConstants.P2M;
import static com.finvasia.refer.reward.data.constants.Constants.StringConstants.P2P;
import static com.finvasia.refer.reward.data.constants.Constants.StringConstants.TPAP;
import static com.finvasia.refer.reward.data.constants.Constants.StringConstants.UPI_REGISTRATION_SUCCESSFUL;

@Service
public class RewardEligibilityService {

    private final ReferAndRewardRepository referAndRewardRepository;

    private final LoggerUtils loggerUtils;

    @Getter
    private Map<String, Object> referAndRewardData;

    private final PropertiesConfig propertiesConfig;

    private final Converter convertUtils;

    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;

    private final DateTimeUtils dateTimeUtils;

    private final Gson gson;
    private final AmazonS3Utils awsUtils;

    private final RewardAsyncService rewardAsyncService;

    public RewardEligibilityService(ReferAndRewardRepository referAndRewardRepository, LoggerUtils loggerUtils,
            @Qualifier("referAndRewardData") Map<String, Object> referAndRewardData,
            PropertiesConfig propertiesConfig,
            Converter convertUtils, RewardTransactionDetailRepository rewardTransactionDetailRepository,
            DateTimeUtils dateTimeUtils, Gson gson, AmazonS3Utils awsUtils,
            @Lazy RewardAsyncService rewardAsyncService) {
        this.referAndRewardRepository = referAndRewardRepository;
        this.loggerUtils = loggerUtils;
        this.referAndRewardData = referAndRewardData;
        this.propertiesConfig = propertiesConfig;
        this.convertUtils = convertUtils;
        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
        this.dateTimeUtils = dateTimeUtils;
        this.gson = gson;
        this.rewardAsyncService = rewardAsyncService;

        this.awsUtils = awsUtils;
    }

    public RewardEventResponse checkRewardEligibility(RewardEventRequest rewardEventRequest) {

        ReferAndReward referAndReward = referAndRewardRepository.findByEventTypeAndMobileNumber(rewardEventRequest.getEventType(), rewardEventRequest.getMobileNumber()).orElse(null);

        if (referAndReward != null) {

            RewardTransactionSummary transactionDetail = rewardTransactionDetailRepository.findByRewardIdOrderByCreatedOnDesc(referAndReward.getId());

            if (StringConstants.BBPS.equalsIgnoreCase(rewardEventRequest.getModuleType())) {

                return checkBbpsRewardEligibility(rewardEventRequest, transactionDetail);

            } else if (StringConstants.BANK.equalsIgnoreCase(rewardEventRequest.getModuleType())) {

                return checkBankRewardEligibility(rewardEventRequest, referAndReward, transactionDetail);

            } else if (StringConstants.ONBOARDING.equalsIgnoreCase(rewardEventRequest.getModuleType())) {

                return checkOnboardRewardEligibility(rewardEventRequest, referAndReward, transactionDetail);
            }
        }

        return new RewardEventResponse();
    }

    private RewardEventResponse checkOnboardRewardEligibility(RewardEventRequest rewardEventRequest,
            ReferAndReward referAndReward, RewardTransactionSummary rewardTransactionDetail) {

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "isRewardEligible: {} ", referAndReward != null);

        RewardEventResponse rewardEventResponse = new RewardEventResponse();

        if (referAndReward != null) {

            WebEngageEvent webEngageEvent = WebEngageEvent.builder().
                    criteria(TriggerCriteriaConstants.SAVING_ACCOUNT_OPENED)
                    .mobileNumber(rewardEventRequest.getMobileNumber())
                    .expiryDate(rewardTransactionDetail.getExpiryDate())
                    .currency(rewardTransactionDetail.getCurrency())
                    .rewardAmount(rewardTransactionDetail.getCurrencyValue())
                    .eventName(WebEngageEventsEnum.REWARD_EARNED.toString())
                    .rewardType(rewardTransactionDetail.getRewardType())
                    .createdOn(rewardTransactionDetail.getCreatedOn())
                    .build();

            //Send Event and user attribute to web engage//
            rewardAsyncService.sendEventAndUserAttributeToWebEngage(webEngageEvent);

            rewardEventResponse.setRewardEligible(true);
        }

        return rewardEventResponse;
    }

    private RewardEventResponse checkBankRewardEligibility(RewardEventRequest rewardEventRequest,
            ReferAndReward referAndReward, RewardTransactionSummary rewardTransactionDetail) {

        Map<String, String> criteriaMap = (Map<String, String>) referAndRewardData.get(rewardEventRequest.getModuleType());

        double transactionAmount = Optional.of(rewardEventRequest.getTransactionAmount())
                .orElse(0.0);

        String transactionType = null;

        if (!rewardEventRequest.getTransactionSubType().equalsIgnoreCase(RewardEventsEnum.BANKING_PAYEE_ADDITION.getEventType())) {

            transactionType = rewardEventRequest.getTransactionSubType();

        }
        String eventType = rewardEventRequest.getEventType();

        int totalTransactions = rewardTransactionDetailRepository.countByRewardAndTransactionSubTypeAndTransactionAmountGreaterThanEqualAndIsEligibleForRetryFalse(referAndReward, transactionType, BigDecimal.valueOf(transactionAmount));

        boolean isPayingEdition = eventType.equalsIgnoreCase(RewardEventsEnum.BANKING_PAYEE_ADDITION.getEventType());

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "isPayingEdition: {} ", isPayingEdition);

        RewardEventResponse rewardEventResponse = new RewardEventResponse();

        if (!CollectionUtils.isEmpty(criteriaMap)) {

            String transactionSubTypeAmount = criteriaMap.get(rewardEventRequest.getTransactionSubType());
            if (totalTransactions == 0 && (isPayingEdition || transactionAmount >= Double.parseDouble(transactionSubTypeAmount))) {

                rewardEventResponse.setRewardEligible(true);

                String criteria;

                if (isPayingEdition) {
                    criteria = TriggerCriteriaConstants.FIRST_PAYEE_ADDITION;
                } else {
                    criteria = TriggerCriteriaConstants.BANK_TRANSFER.replace("{type}", transactionType.replaceAll("_", "")).replace("{amount}", transactionSubTypeAmount);
                }

                WebEngageEvent webEngageEvent = WebEngageEvent.builder().
                        criteria(criteria)
                        .mobileNumber(rewardEventRequest.getMobileNumber())
                        .expiryDate(rewardTransactionDetail.getExpiryDate())
                        .currency(rewardTransactionDetail.getCurrency())
                        .rewardAmount(rewardTransactionDetail.getCurrencyValue())
                        .eventName(WebEngageEventsEnum.REWARD_EARNED.toString())
                        .rewardType(rewardTransactionDetail.getRewardType())
                        .createdOn(rewardTransactionDetail.getCreatedOn())
                        .build();
                //Send Event and user attribute to web engage//
                rewardAsyncService.sendEventAndUserAttributeToWebEngage(webEngageEvent);

            }
        } else {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Refer And Reward Criteria File is Empty");
        }

        return rewardEventResponse;
    }

    private RewardEventResponse checkBbpsRewardEligibility(RewardEventRequest rewardEventRequest,
            RewardTransactionSummary rewardTransactionDetail) {

        String transactionSubType = rewardEventRequest.getTransactionSubType();

        Map<String, Object> paymentTypeCriteria = (Map<String, Object>) referAndRewardData.get(rewardEventRequest.getModuleType());

        if (CollectionUtils.isEmpty(paymentTypeCriteria)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Record Found in Refer And Reward S3 File");

            return new RewardEventResponse(false);
        }
        boolean isCategoryExist = paymentTypeCriteria.containsKey(transactionSubType);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "isCategoryExist: {}", isCategoryExist);

        if (isCategoryExist) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "transactionSubType: {}", transactionSubType);

            var eligibleAmount = (String) paymentTypeCriteria.get(transactionSubType);

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Criteria for category: {}  | transaction amount: {}", transactionSubType, eligibleAmount);

            boolean isEligible = isRewardEligibleByAmount(rewardEventRequest.getTransactionAmount(), eligibleAmount);

            if (isEligible) {
                //Send Event to web engage//

                String criteria = TriggerCriteriaConstants.BBPS_PAYMENT.replace("{type}", transactionSubType.replaceAll("_", "")).replace("{amount}", eligibleAmount);

                WebEngageEvent webEngageEvent = WebEngageEvent.builder().
                        criteria(criteria)
                        .mobileNumber(rewardEventRequest.getMobileNumber())
                        .expiryDate(rewardTransactionDetail.getExpiryDate())
                        .currency(rewardTransactionDetail.getCurrency())
                        .rewardAmount(rewardTransactionDetail.getCurrencyValue())
                        .eventName(WebEngageEventsEnum.REWARD_EARNED.toString())
                        .rewardType(rewardTransactionDetail.getRewardType())
                        .createdOn(rewardTransactionDetail.getCreatedOn())
                        .build();

                //Send Event and user attribute to web engage//
                rewardAsyncService.sendEventAndUserAttributeToWebEngage(webEngageEvent);

                return new RewardEventResponse(true);

            } else {

                loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Eligible By Amount ");

            }
        }
        boolean isRewardEligible = checkBbpsTransactionCountEligibility(rewardEventRequest, paymentTypeCriteria);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "isRewardEligible by TransactionCount: {} ", isRewardEligible);

        return new RewardEventResponse(isRewardEligible);
    }

    private boolean checkBbpsTransactionCountEligibility(RewardEventRequest rewardEventRequest,
            Map<String, Object> paymentTypeCriteria) {

        ReferAndReward referAndReward = referAndRewardRepository.findByEventTypeAndMobileNumber(rewardEventRequest.getEventType(), rewardEventRequest.getMobileNumber()).orElse(null);

        if (Objects.isNull(referAndReward)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Found By EventType : {} |  and Mobile Number  : {}", rewardEventRequest.getEventType(), rewardEventRequest.getMobileNumber());

            return false;
        }

        int totalTransaction = rewardTransactionDetailRepository.countByRewardIdAndTransactionTypeAndIsEligibleForRetryFalse(referAndReward.getId(), StringConstants.BBPS_TRANSACTION_TYPE);

        List<String> transactionCriteria = (List<String>) paymentTypeCriteria.get("BillPayments");

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Total Transaction : {}", totalTransaction);

        boolean isEligible = transactionCriteria.contains(String.valueOf(totalTransaction));

        if (isEligible) {

            String criteria = TriggerCriteriaConstants.BBPS_BILL_PAYMENT.replace("{count}", String.valueOf(totalTransaction));

            RewardTransactionSummary rewardTransactionDetail = rewardTransactionDetailRepository.findByRewardIdOrderByCreatedOnDesc(referAndReward.getId());

            WebEngageEvent webEngageEvent = WebEngageEvent.builder().
                    criteria(criteria)
                    .mobileNumber(referAndReward.getMobileNumber())
                    .expiryDate(rewardTransactionDetail.getExpiryDate())
                    .currency(rewardTransactionDetail.getCurrency())
                    .rewardAmount(rewardTransactionDetail.getCurrencyValue())
                    .eventName(WebEngageEventsEnum.REWARD_EARNED.toString())
                    .rewardType(rewardTransactionDetail.getRewardType())
                    .createdOn(rewardTransactionDetail.getCreatedOn())
                    .build();
            //Send Event and user attribute to web engage//
            rewardAsyncService.sendEventAndUserAttributeToWebEngage(webEngageEvent);
        }

        return isEligible;

    }

    private boolean isRewardEligibleByAmount(double amountCriteria, String eligibleAmount) {
        return amountCriteria >= Double.parseDouble(eligibleAmount);
    }

    public void refreshRewardFile() {
        String rewardString = awsUtils.readFileAsStringFromS3(propertiesConfig.getS3BucketName(), propertiesConfig.getReferAndRewardFileUrl());

        referAndRewardData = convertUtils.convertStringToJson(rewardString);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "file Data : {}", referAndRewardData);
    }

    public RewardEventResponse checkTpapRewardEligibility(ReferAndReward referAndReward, String transactionType,
            Double transactionAmount) {

        if (referAndReward.getEventType().equalsIgnoreCase(RewardEventsEnum.TPAP_UPI_REGISTRATION.getEventType()) ||
                referAndReward.getEventType().equalsIgnoreCase(RewardEventsEnum.TPAP_RUPAY_CC.getEventType())) {
            return new RewardEventResponse(true);
        }
        Date startDate = dateTimeUtils.startOfMonth();
        Date endDate = dateTimeUtils.currentDate();
        long rewardId = referAndReward.getId();
        Object jsonObject = referAndRewardData.get(TPAP);
        MonthlyUpiRewardStats criteria = null;
        if (Objects.nonNull(jsonObject)) {
            String jsonString = gson.toJson(jsonObject);
            criteria = gson.fromJson(jsonString, MonthlyUpiRewardStats.class);
        }
        Long amountCriteria = criteria.getUpiPerMonthHighTransactionCriteria().getAmount();
        MonthlyUpiTransactionStats monthlyUpiTransactionStats = rewardTransactionDetailRepository.getMonthlyUpiTransactionStats(rewardId, amountCriteria, startDate, endDate);


        boolean highAmountTransaction = transactionAmount >= amountCriteria;
        boolean isP2POrP2M = P2P.equalsIgnoreCase(transactionType) || P2M.equalsIgnoreCase(transactionType);

        if (isP2POrP2M || highAmountTransaction) {
            int totalTxn = rewardTransactionDetailRepository.countByRewardIdAndTransactionTypeAndIsEligibleForRetryFalse(rewardId, transactionType);

            if (criteria.getFirstP2PAndP2MTransaction() == totalTxn) {

                loggerUtils.printLogStatement(LogLevelEnum.INFO, "First P2P or P2M transaction");

                return new RewardEventResponse(true);
            }

            Long threeP2PTransaction = criteria.getThreeP2PTransaction();

            Long twoP2MTransaction = criteria.getTwoP2MTransaction();

            Long twoP2PTransaction = criteria.getTwoP2PTransaction();

            Long threeP2MTransaction = criteria.getThreeP2MTransaction();

            boolean comboEligible = (Objects.equals(monthlyUpiTransactionStats.getP2pTxnCount(), threeP2PTransaction) && Objects.equals(monthlyUpiTransactionStats.getP2mTxnCount(), twoP2MTransaction)) || (Objects.equals(monthlyUpiTransactionStats.getP2pTxnCount(), twoP2PTransaction) && Objects.equals(monthlyUpiTransactionStats.getP2mTxnCount(), threeP2MTransaction));

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "p2p transaction count :{} , and p2m transaction count :{}", monthlyUpiTransactionStats.getP2pTxnCount(), monthlyUpiTransactionStats.getP2mTxnCount());

            Long upiPerMonthHighTxnCriteriaCount = criteria.getUpiPerMonthHighTransactionCriteria()
                    .getTransactionCount();
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "upi per month transaction criteria count :{}", monthlyUpiTransactionStats.getHighValueTxnCount());

            if (comboEligible || Objects.equals(monthlyUpiTransactionStats.getHighValueTxnCount(), upiPerMonthHighTxnCriteriaCount)) {
                return new RewardEventResponse(true);
            }

            Long seventhMonthlyUpiTransaction = criteria.getSeventMonthlyUpiTransaction();
            if (Objects.equals(monthlyUpiTransactionStats.getTotalTxnCount(), seventhMonthlyUpiTransaction)) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "seventh monthly upi transaction");
                return new RewardEventResponse(true);
            }
        }

        return new RewardEventResponse(false);
    }

    @Transactional(readOnly = true)
    public boolean checkIfAlreadyProcessed(String eventType, String mobileNumber) {

        ReferAndReward referAndReward = referAndRewardRepository.findByEventTypeAndMobileNumber(eventType, mobileNumber).orElse(null);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "checkIfAlreadyProcessed :: referAndReward :: {}", referAndReward);

        if (Objects.isNull(referAndReward)) {
            return false;
        }

        return referAndReward.getTransactionDetailList().stream().anyMatch(RewardTransactionDetail::isEligibleForReferAndReward);
    }
}