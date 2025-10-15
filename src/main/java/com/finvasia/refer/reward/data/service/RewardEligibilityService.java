package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.BankingRewardEnum;
import com.finvasia.common.enums.BbpsRewardEnum;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.enums.ModuleNameEnum;
import com.finvasia.common.enums.TpapRewardEnum;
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
import com.finvasia.refer.reward.data.dto.RewardTransactionCount;
import com.finvasia.refer.reward.data.model.WebEngageEvent;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import com.google.gson.Gson;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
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

@Slf4j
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

    private final Map<String, Object> referAndRewardMessage;

    public RewardEligibilityService(ReferAndRewardRepository referAndRewardRepository, LoggerUtils loggerUtils,
            @Qualifier("referAndRewardData") Map<String, Object> referAndRewardData,
            PropertiesConfig propertiesConfig,
            Converter convertUtils, RewardTransactionDetailRepository rewardTransactionDetailRepository,
            DateTimeUtils dateTimeUtils, Gson gson, AmazonS3Utils awsUtils,
            @Lazy RewardAsyncService rewardAsyncService, Map<String, Object> referAndRewardMessage) {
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
        this.referAndRewardMessage = referAndRewardMessage;
    }

    public RewardEventResponse checkRewardEligibility(RewardEventRequest rewardEventRequest) {

        ReferAndReward referAndReward = referAndRewardRepository.findByEventTypeAndMobileNumber(rewardEventRequest.getEventType(), rewardEventRequest.getMobileNumber()).orElse(null);

        if (referAndReward != null) {

            RewardTransactionSummary transactionDetail = rewardTransactionDetailRepository.findByRewardIdOrderByCreatedOnDesc(referAndReward.getId());

            if (ModuleNameEnum.BBPS.getValue().equalsIgnoreCase(rewardEventRequest.getModuleType())) {

                return checkBbpsRewardEligibility(rewardEventRequest, transactionDetail);

            } else if (ModuleNameEnum.ONBOARDING.getValue().equalsIgnoreCase(rewardEventRequest.getModuleType())) {

                return checkOnboardRewardEligibility(rewardEventRequest, referAndReward, transactionDetail);
            } else if (StringConstants.BANK.equalsIgnoreCase(rewardEventRequest.getModuleType())) {

                return checkBankRewardEligibility(rewardEventRequest, referAndReward);

            }
        } else {
            if ("BANK".equalsIgnoreCase(rewardEventRequest.getModuleType())) {

                return checkBankRewardEligibility(rewardEventRequest, referAndReward);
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
            ReferAndReward referAndReward) {

        Map<String, String> criteriaMap = (Map<String, String>) referAndRewardData.get(rewardEventRequest.getModuleType());

        double transactionAmount = Optional.of(rewardEventRequest.getTransactionAmount())
                .orElse(0.0);

        String transactionType = null;

        if (!BankingRewardEnum.PAYEE_ADDITION.getValue().equalsIgnoreCase(rewardEventRequest.getTransactionSubType())) {

            transactionType = rewardEventRequest.getTransactionSubType();

        }
        String eventType = rewardEventRequest.getEventType();

        int totalTransactions = rewardTransactionDetailRepository.countByRewardAndTransactionSubTypeAndTransactionAmountGreaterThanEqualAndIsEligibleForRetryFalse(referAndReward, transactionType, BigDecimal.valueOf(transactionAmount));

        boolean isPayingEdition = eventType.equalsIgnoreCase(BankingRewardEnum.PAYEE_ADDITION.getValue());

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "isPayingEdition: {} ", isPayingEdition);

        RewardEventResponse rewardEventResponse = new RewardEventResponse();

        if (!CollectionUtils.isEmpty(criteriaMap)) {

            String transactionSubTypeAmount = criteriaMap.get(rewardEventRequest.getTransactionSubType());
            if (totalTransactions == 0 && (isPayingEdition || transactionAmount >= Double.parseDouble(transactionSubTypeAmount))) {

                rewardEventResponse.setRewardEligible(true);
                rewardEventResponse.setMessage(getEligibleMessage(transactionType, false, StringConstants.BANK));
                rewardEventResponse.setEventType(BankingRewardEnum.BANK_TRANSFER.getValue());

                //TODO: need to be discuss with savita , as per my understanding this code will never execute
                String criteria;

//                if (isPayingEdition) {
//                    criteria = TriggerCriteriaConstants.FIRST_PAYEE_ADDITION;
//                } else {
//                    criteria = TriggerCriteriaConstants.BANK_TRANSFER.replace("{type}", transactionType.replaceAll("_", "")).replace("{amount}", transactionSubTypeAmount);
//                }

//                WebEngageEvent webEngageEvent = WebEngageEvent.builder().
//                        criteria(criteria)
//                        .mobileNumber(rewardEventRequest.getMobileNumber())
//                        .expiryDate(rewardTransactionDetail.getExpiryDate())
//                        .currency(rewardTransactionDetail.getCurrency())
//                        .rewardAmount(rewardTransactionDetail.getCurrencyValue())
//                        .eventName(WebEngageEventsEnum.REWARD_EARNED.toString())
//                        .rewardType(rewardTransactionDetail.getRewardType())
//                        .createdOn(rewardTransactionDetail.getCreatedOn())
//                        .build();
                //Send Event and user attribute to web engage//
                //  rewardAsyncService.sendEventAndUserAttributeToWebEngage(webEngageEvent);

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

            return new RewardEventResponse(false, null, null);
        }
        boolean isCategoryExist = paymentTypeCriteria.containsKey(transactionSubType);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "isCategoryExist: {}", isCategoryExist);
        RewardTransactionCount rewardTransactionCount = checkBbpsTransactionCountEligibility(rewardEventRequest, paymentTypeCriteria);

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
                String checkEligibleMessage = getEligibleMessage(transactionSubType, false, ModuleNameEnum.BBPS.getValue().toUpperCase());

                return new RewardEventResponse(true, checkEligibleMessage, BbpsRewardEnum.EVENT_TYPE.getValue());

            } else {

                loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Eligible By Amount ");

            }
        }

        updateRewardMessageIdIfTransactionIsEligible(rewardTransactionCount);
        String checkEligibleMessage = getEligibleMessage(String.valueOf(rewardTransactionCount.count()), true, ModuleNameEnum.BBPS.getValue().toUpperCase());
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "isRewardEligible by TransactionCount:= {} : message = {} : count = {}  ", rewardTransactionCount.isEligible(), checkEligibleMessage, rewardTransactionCount.count());

        return new RewardEventResponse(rewardTransactionCount.isEligible(), checkEligibleMessage, BbpsRewardEnum.EVENT_TYPE.getValue());
    }

    private void updateRewardMessageIdIfTransactionIsEligible(RewardTransactionCount rewardTransactionCount) {

        Optional<RewardTransactionDetail> rewardTransactionDetail1 = rewardTransactionDetailRepository.findById(rewardTransactionCount.rewardTransactionDetailId());
        if (rewardTransactionDetail1.isPresent() && rewardTransactionCount.isEligible()) {
            RewardTransactionDetail rewardTransactionDetail2 = rewardTransactionDetail1.get();
            rewardTransactionDetail2.setRewardMessageId(rewardTransactionCount.count());
            rewardTransactionDetailRepository.save(rewardTransactionDetail2);
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "update message count based on transaction count : {}", rewardTransactionCount.count());
        } else {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Reward is not eligible for this transaction: {} with count : {}", rewardTransactionCount.isEligible(), rewardTransactionCount.count());
        }
    }

    private String getEligibleMessage(String transactionSubType, boolean isCount, String moduleType) {
        if (isCount) {
            transactionSubType = transactionSubType.equals("1") ? transactionSubType + "st" : transactionSubType + "th";
        }
        Map<String, Object> rewardMessageMap = (Map<String, Object>) referAndRewardMessage.get(moduleType);
        if (!CollectionUtils.isEmpty(rewardMessageMap)) {
            Map<String, Object> checkEligiblityMessageMap = (Map<String, Object>) rewardMessageMap.get(StringConstants.CHECKELIGIBILITY_MESSAGE);
            if (!CollectionUtils.isEmpty(checkEligiblityMessageMap)) {
                Map<String, Object> categoriesMap = (Map<String, Object>) checkEligiblityMessageMap.get(transactionSubType);
                if (!CollectionUtils.isEmpty(categoriesMap)) {
                    String message = categoriesMap.get(StringConstants.MESSAGE).toString();
                    message = message.contains(StringConstants.AMOUNT_KEY) ? message.replace(StringConstants.AMOUNT_KEY, categoriesMap.get("amount").toString()) : message;
                    return message;

                }
            }
        }
        return null;
    }

    private RewardTransactionCount checkBbpsTransactionCountEligibility(RewardEventRequest rewardEventRequest,
            Map<String, Object> paymentTypeCriteria) {

        ReferAndReward referAndReward = referAndRewardRepository.findByEventTypeAndMobileNumber(rewardEventRequest.getEventType(), rewardEventRequest.getMobileNumber()).orElse(null);
        List<RewardTransactionDetail> rewardTransactionDetails = rewardTransactionDetailRepository.findByRewardId(referAndReward.getId());
        long rewardTransactionDetailId = rewardTransactionDetails.stream().mapToLong(RewardTransactionDetail::getId).max().getAsLong();
        if (Objects.isNull(referAndReward)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Found By EventType : {} |  and Mobile Number  : {}", rewardEventRequest.getEventType(), rewardEventRequest.getMobileNumber());

            return new RewardTransactionCount(false, 0, 0);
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

        return new RewardTransactionCount(isEligible, totalTransaction, rewardTransactionDetailId);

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

        if (TpapRewardEnum.UPI_REGISTRATION.getValue().equalsIgnoreCase(referAndReward.getEventType()) ||
                TpapRewardEnum.RUPAY_CC.getValue().equalsIgnoreCase(referAndReward.getEventType())) {
            return new RewardEventResponse(true, null, null);
        }
        Date startDate = dateTimeUtils.startOfMonth();
        Date endDate = dateTimeUtils.currentDate();
        long rewardId = referAndReward.getId();
        Object jsonObject = referAndRewardData.get(ModuleNameEnum.TPAP.getValue().toUpperCase());
        MonthlyUpiRewardStats criteria = null;
        if (Objects.nonNull(jsonObject)) {
            String jsonString = gson.toJson(jsonObject);
            criteria = gson.fromJson(jsonString, MonthlyUpiRewardStats.class);
        }
        Long amountCriteria = criteria.getUpiPerMonthHighTransactionCriteria().getAmount();
        MonthlyUpiTransactionStats monthlyUpiTransactionStats = rewardTransactionDetailRepository.getMonthlyUpiTransactionStats(rewardId, amountCriteria, startDate, endDate);


        boolean highAmountTransaction = transactionAmount >= amountCriteria;
        boolean isP2POrP2M = TpapRewardEnum.P2P.getValue().equalsIgnoreCase(transactionType) ||
                TpapRewardEnum.P2M.getValue().equalsIgnoreCase(transactionType);

        if (isP2POrP2M || highAmountTransaction) {
            int totalTxn = rewardTransactionDetailRepository.countByRewardIdAndTransactionTypeAndIsEligibleForRetryFalse(rewardId, transactionType);

            if (criteria.getFirstP2PAndP2MTransaction() == totalTxn) {

                loggerUtils.printLogStatement(LogLevelEnum.INFO, "First P2P or P2M transaction");

                return new RewardEventResponse(true, null, null);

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
                return new RewardEventResponse(true, null, null);

            }

            Long seventhMonthlyUpiTransaction = criteria.getSeventMonthlyUpiTransaction();
            if (Objects.equals(monthlyUpiTransactionStats.getTotalTxnCount(), seventhMonthlyUpiTransaction)) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "seventh monthly upi transaction");
                return new RewardEventResponse(true, null, null);

            }
        }

        return new RewardEventResponse(false
                , null, null);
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