package com.finvasia.refer.reward.data.service;

import com.finvasia.common.dto.reward.RewardEventResponse;
import com.finvasia.common.enums.BankingRewardEnum;
import com.finvasia.common.enums.BbpsRewardEnum;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.enums.ModuleNameEnum;
import com.finvasia.common.enums.OnboardingRewardEnum;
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
import com.finvasia.refer.reward.data.dto.RewardEligibilityMessage;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardTransactionCount;
import com.finvasia.refer.reward.data.enums.RewardEventMessageEnum;
import com.finvasia.refer.reward.data.enums.WebEngageEventType;
import com.finvasia.refer.reward.data.model.WebEngageEvent;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import com.google.gson.Gson;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Slf4j
@Service
public class RewardEligibilityService {

    private final ReferAndRewardRepository referAndRewardRepository;

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final Converter convertUtils;
    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;
    private final DateTimeUtils dateTimeUtils;
    private final Gson gson;
    private final AmazonS3Utils awsUtils;
    private final RewardAsyncService rewardAsyncService;
    private final Map<String, Object> eligibilityMessage;
    @Getter
    private Map<String, Object> referAndRewardData;

    public RewardEligibilityService(ReferAndRewardRepository referAndRewardRepository, LoggerUtils loggerUtils,
            @Qualifier("referAndRewardData") Map<String, Object> referAndRewardData,
            PropertiesConfig propertiesConfig,
            Converter convertUtils, RewardTransactionDetailRepository rewardTransactionDetailRepository,
            DateTimeUtils dateTimeUtils, Gson gson, AmazonS3Utils awsUtils,
            @Lazy RewardAsyncService rewardAsyncService,
            @Lazy @Qualifier("eligibilityMessage") Map<String, Object> eligibilityMessage) {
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
        this.eligibilityMessage = eligibilityMessage;
    }

    public RewardEventResponse checkRewardEligibility(RewardEventRequest rewardEventRequest) {

        ReferAndReward referAndReward = referAndRewardRepository.findByEventTypeAndMobileNumber(rewardEventRequest.getEventType(), rewardEventRequest.getMobileNumber()).orElse(null);

        if (StringUtils.hasText(rewardEventRequest.getModuleType())) {

            if (ModuleNameEnum.BBPS.getValue().equalsIgnoreCase(rewardEventRequest.getModuleType())) {
                return checkBbpsRewardEligibility(rewardEventRequest, referAndReward);

            }
            if (StringConstants.BANK.equalsIgnoreCase(rewardEventRequest.getModuleType())) {

                return checkBankRewardEligibility(rewardEventRequest, referAndReward);

            }
        }
        return new RewardEventResponse();
    }

    private RewardEventResponse checkBankRewardEligibility(RewardEventRequest rewardEventRequest,
            ReferAndReward referAndReward) {

        String eventType = rewardEventRequest.getEventType();
        boolean isPayingEdition = BankingRewardEnum.PAYEE_ADDITION.getValue().equalsIgnoreCase(eventType);
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "isPayingEdition: {} ", isPayingEdition);

        RewardEventResponse rewardEventResponse = new RewardEventResponse();
        if (isPayingEdition) {
            return handlePayeeAddition(referAndReward, rewardEventResponse);
        } else {
            return handleBankingTransactionByTransactionType(rewardEventResponse, referAndReward, rewardEventRequest);
        }

    }

    private RewardEventResponse handleBankingTransactionByTransactionType(RewardEventResponse rewardEventResponse,
            ReferAndReward referAndReward, RewardEventRequest rewardEventRequest) {
        double transactionAmount = Optional.of(rewardEventRequest.getTransactionAmount()).orElse(0.0);
        Map<String, String> criteriaMap = (Map<String, String>) referAndRewardData.get(StringConstants.BANK);

        if (!CollectionUtils.isEmpty(criteriaMap)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Banking Module Criteria :{}", criteriaMap);

            String transactionType = rewardEventRequest.getTransactionSubType();
            String transactionSubTypeAmount = criteriaMap.get(transactionType);
            int totalTransactions = rewardTransactionDetailRepository
                    .countEligibleTransactions(
                            referAndReward, transactionType, BigDecimal.valueOf(Long.parseLong(transactionSubTypeAmount)));

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Total Number of Transaction with transaction_type = {}  totalTransactions={}", transactionType, totalTransactions);

            if (totalTransactions == 0 && StringUtils.hasText(transactionSubTypeAmount)
                    && transactionAmount > Double.parseDouble(transactionSubTypeAmount)) {
                return getRewardEventResponses(rewardEventResponse, transactionType);
            }
        }
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Refer And Reward Criteria File is Empty");
        return new RewardEventResponse(false, null, null);
    }

    private RewardEventResponse handlePayeeAddition(ReferAndReward referAndReward,
            RewardEventResponse rewardEventResponse) {

        boolean isEligible = referAndReward.getTransactionDetailList().stream().anyMatch(transactionDetail -> transactionDetail.isEligibleForReferAndReward());
        if (isEligible) {
            String transactionType = referAndReward.getEventType();
            processAndUpdateIsReferAndRewardEligibleFofPayAddition(referAndReward, false);
            return getRewardEventResponses(rewardEventResponse, transactionType);
        }
        return new RewardEventResponse(false, null, null);
    }

    private RewardEventResponse getRewardEventResponses(RewardEventResponse rewardEventResponse,
            String transactionType) {
        RewardEligibilityMessage rewardEligibilityMessage = getEligibleMessage(transactionType, StringConstants.BANK.toLowerCase());
        if (Objects.nonNull(rewardEligibilityMessage)) {
            rewardEventResponse.setRewardEligible(true);
            String message = StringUtils.hasText(rewardEligibilityMessage.message()) ? rewardEligibilityMessage.message() : null;
            String title = StringUtils.hasText(rewardEligibilityMessage.title()) ? rewardEligibilityMessage.title() : null;

            rewardEventResponse.setMessage(message);
            rewardEventResponse.setTitle(title);
            return rewardEventResponse;
        }
        return null;
    }

    private RewardEventResponse checkBbpsRewardEligibility(RewardEventRequest rewardEventRequest,
            ReferAndReward referAndReward) {

        String transactionSubType = rewardEventRequest.getTransactionSubType();
        String mobileNumber = rewardEventRequest.getMobileNumber();
        String eventType = rewardEventRequest.getEventType();
        Map<String, Object> paymentTypeCriteria = (Map<String, Object>) referAndRewardData.get(StringConstants.BBPS);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Criteria for category: {}", paymentTypeCriteria);

        if (!CollectionUtils.isEmpty(paymentTypeCriteria)) {

            if (isCategoryExist(transactionSubType, paymentTypeCriteria)) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "transactionSubType: {}", transactionSubType);

                var eligibleAmount = (String) paymentTypeCriteria.get(transactionSubType);

                loggerUtils.printLogStatement(LogLevelEnum.INFO, "Criteria for category: {}  | transaction amount: {}", transactionSubType, eligibleAmount);

                if (isRewardEligibleByAmount(rewardEventRequest.getTransactionAmount(), eligibleAmount)) {

                    String criteria = TriggerCriteriaConstants.BBPS_PAYMENT.replace("{type}", transactionSubType.replaceAll("_", "")).replace("{amount}", eligibleAmount);
                    RewardTransactionSummary transactionDetail = rewardTransactionDetailRepository.findByRewardIdOrderByCreatedOnDesc(referAndReward.getId());

                    if (Objects.nonNull(transactionDetail)) {
                        sendWebEngageEvent(criteria, mobileNumber, transactionDetail);
                    }
                    RewardEligibilityMessage checkEligibleMessage = getEligibleMessage(transactionSubType.toLowerCase(), ModuleNameEnum.BBPS.getValue());
                    String message = StringUtils.hasText(checkEligibleMessage.message()) ? checkEligibleMessage.message() : null;
                    String title = StringUtils.hasText(checkEligibleMessage.title()) ? checkEligibleMessage.title() : null;
                    return new RewardEventResponse(true, message, title);

                } else {

                    loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Eligible By Amount ");

                }
            }
            RewardTransactionCount rewardTransactionCount = checkBbpsTransactionCountEligibility(mobileNumber, eventType);
            RewardEligibilityMessage rewardEligibilityMessage = getEligibleMessage(rewardTransactionCount.count(), ModuleNameEnum.BBPS.getValue());
            if (Objects.nonNull(rewardEligibilityMessage)) {
                String message = StringUtils.hasText(rewardEligibilityMessage.message()) ? rewardEligibilityMessage.message() : null;
                String title = StringUtils.hasText(rewardEligibilityMessage.title()) ? rewardEligibilityMessage.title() : null;
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "isRewardEligible by TransactionCount:= {} : message = {} : count = {}  ", rewardTransactionCount.isEligible(), message, rewardTransactionCount.count());

                return new RewardEventResponse(rewardTransactionCount.isEligible(), message, title);
            }
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Message Criteria met");
        }

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Record Found in Refer And Reward S3 File");

        return new RewardEventResponse(false, null, null);

    }

    private boolean isCategoryExist(String transactionSubType, Map<String, Object> paymentTypeCriteria) {
        return paymentTypeCriteria.containsKey(transactionSubType);
    }

    private void sendWebEngageEvent(String criteria, String mobileNumber,
            RewardTransactionSummary rewardTransactionDetail) {

        WebEngageEvent webEngageEvent = WebEngageEvent.builder().
                criteria(criteria)
                .mobileNumber(mobileNumber)
                .expiryDate(rewardTransactionDetail.getExpiryDate())
                .currency(rewardTransactionDetail.getCurrency())
                .rewardAmount(rewardTransactionDetail.getCurrencyValue())
                .eventName(WebEngageEventsEnum.REWARD_EARNED.toString())
                .rewardType(rewardTransactionDetail.getRewardType())
                .createdOn(rewardTransactionDetail.getCreatedOn())
                .build();
        rewardAsyncService.sendEventAndUserAttributeToWebEngage(webEngageEvent);
    }

    private RewardEligibilityMessage getEligibleMessage(String transactionSubType, String moduleType) {

        Map<String, Object> rewardMessageMap = (Map<String, Object>) eligibilityMessage.get(StringConstants.CHECK_ELIGIBILITY_MESSAGE);
        if (!CollectionUtils.isEmpty(rewardMessageMap)) {

            Map<String, Object> checkEligiblityMessageMap = (Map<String, Object>) rewardMessageMap.get(moduleType);
            if (!CollectionUtils.isEmpty(checkEligiblityMessageMap)) {

                Map<String, Object> categoriesMap = (Map<String, Object>) checkEligiblityMessageMap.get(transactionSubType);
                if (!CollectionUtils.isEmpty(categoriesMap)) {

                    String message = categoriesMap.get(StringConstants.MESSAGE).toString();

                    return new RewardEligibilityMessage(message.contains(StringConstants.AMOUNT_KEY) ? message.replace(StringConstants.AMOUNT_KEY, categoriesMap.get("amount").toString()) : message, categoriesMap.get(StringConstants.REWARD_TITLE).toString());
                }
            }
        }
        return null;
    }

    private RewardTransactionCount checkBbpsTransactionCountEligibility(String mobileNumber, String eventType) {

        ReferAndReward referAndReward = referAndRewardRepository.findByEventTypeAndMobileNumber(eventType, mobileNumber).orElse(null);
        if (Objects.nonNull(referAndReward)) {
            List<RewardTransactionDetail> rewardTransactionDetails = rewardTransactionDetailRepository.findByRewardId(referAndReward.getId());
            long rewardTransactionDetailId = rewardTransactionDetails.stream().mapToLong(RewardTransactionDetail::getId).max().orElseThrow();
            if (Objects.isNull(referAndReward)) {

                loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Found By EventType : {} |  and Mobile Number  : {}", eventType, mobileNumber);

                return new RewardTransactionCount(false, null, 0);
            }

            int totalTransaction = rewardTransactionDetailRepository.countByRewardIdAndTransactionTypeAndIsEligibleForRetryFalse(referAndReward.getId(), StringConstants.BBPS_TRANSACTION_TYPE);
            String totalTransactions = String.valueOf(totalTransaction);
            Map<String, Object> paymentTypeCriteria = (Map<String, Object>) referAndRewardData.get(StringConstants.BBPS);
            List<String> transactionCriteria = (List<String>) paymentTypeCriteria.get("BillPayments");

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Total Transaction : {}", totalTransaction);

            boolean isEligible = transactionCriteria.contains(totalTransactions);

            if (isEligible) {

                String criteria = TriggerCriteriaConstants.BBPS_BILL_PAYMENT.replace("{count}", totalTransactions);

                RewardTransactionSummary rewardTransactionDetail = rewardTransactionDetailRepository.findByRewardIdOrderByCreatedOnDesc(referAndReward.getId());
                sendWebEngageEvent(criteria, mobileNumber, rewardTransactionDetail);
            }

            return new RewardTransactionCount(isEligible, totalTransactions.toLowerCase(), rewardTransactionDetailId);
        }

        return null;
    }

    private boolean isRewardEligibleByAmount(double amountCriteria, String eligibleAmount) {
        return amountCriteria > Double.parseDouble(eligibleAmount);
    }

    public void refreshRewardFile() {
        String rewardString = awsUtils.readFileAsStringFromS3(propertiesConfig.getS3BucketName(), propertiesConfig.getReferAndRewardFileUrl());
        awsUtils.readFileAsStringFromS3(propertiesConfig.getS3BucketName(), propertiesConfig.getEligibilityRewardMessageFileUrl());
        awsUtils.readFileAsStringFromS3(propertiesConfig.getS3BucketName(), propertiesConfig.getRewardMessageFileUrl());
        referAndRewardData = convertUtils.convertStringToJson(rewardString);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "file Data : {}", referAndRewardData);
    }

    public RewardEventResponse checkTpapRewardEligibility(ReferAndReward referAndReward, String transactionType,
            Double transactionAmount) {

        if (TpapRewardEnum.UPI_REGISTRATION.getValue().equalsIgnoreCase(referAndReward.getEventType()) ||
                TpapRewardEnum.RUPAY_CC.getValue().equalsIgnoreCase(referAndReward.getEventType())) {


            RewardEligibilityMessage rewardEligibilityMessage = getEligibleMessage(TpapRewardEnum.UPI_REGISTRATION.getValue().equalsIgnoreCase(referAndReward.getEventType()) ? TpapRewardEnum.UPI_REGISTRATION.getMessageId() : TpapRewardEnum.RUPAY_CC.getMessageId(), TpapRewardEnum.UPI.getValue().toLowerCase());
            return new RewardEventResponse(true, rewardEligibilityMessage.message(), rewardEligibilityMessage.title());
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
                assignRewardMessageId(referAndReward, String.valueOf(monthlyUpiTransactionStats.getHighValueTxnCount()), 0.0);
                RewardEligibilityMessage rewardEligibilityMessage = getEligibleMessage(transactionType.toLowerCase(), TpapRewardEnum.UPI.getValue().toLowerCase());
                return new RewardEventResponse(true, rewardEligibilityMessage.message(), rewardEligibilityMessage.title());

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
                assignRewardMessageId(referAndReward, String.valueOf(monthlyUpiTransactionStats.getHighValueTxnCount()), 0.0);
                RewardEligibilityMessage rewardEligibilityMessage = getEligibleMessage(String.valueOf(monthlyUpiTransactionStats.getHighValueTxnCount()), TpapRewardEnum.UPI.getValue().toLowerCase());
                return new RewardEventResponse(true, rewardEligibilityMessage.message(), rewardEligibilityMessage.title());

            }

            Long seventhMonthlyUpiTransaction = criteria.getSeventMonthlyUpiTransaction();
            if (Objects.equals(monthlyUpiTransactionStats.getTotalTxnCount(), seventhMonthlyUpiTransaction)) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "seventh monthly upi transaction");
                assignRewardMessageId(referAndReward, String.valueOf(seventhMonthlyUpiTransaction), 0.0);
                RewardEligibilityMessage rewardEligibilityMessage = getEligibleMessage(String.valueOf(seventhMonthlyUpiTransaction), TpapRewardEnum.UPI.getValue().toLowerCase());
                return new RewardEventResponse(true, rewardEligibilityMessage.message(), rewardEligibilityMessage.title());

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

        return referAndReward.getTransactionDetailList().stream().anyMatch(RewardTransactionDetail::isEligibleForRetry);
    }


    public void assignRewardMessageId(ReferAndReward referAndReward, String transactionType,
            double transactionAmount) {
        String eventType = referAndReward.getEventType();

        if (BankingRewardEnum.BANK_TRANSFER.getValue().equalsIgnoreCase(referAndReward.getEventType())
                || BankingRewardEnum.PAYEE_ADDITION.getValue().equalsIgnoreCase(referAndReward.getEventType())
                || BankingRewardEnum.FD_CREATE.getValue().equalsIgnoreCase(referAndReward.getEventType())) {
            handleBankingTransaction(referAndReward, transactionType, transactionAmount);

        } else if (WebEngageEventType.SA_AGGREGATOR.getValue().equalsIgnoreCase(eventType)) {
            updateMessageId(RewardEventMessageEnum.SA_AGGREGATOR.getValue(), referAndReward);
        } else if (WebEngageEventType.FULL_KYC_COMPLETION.getValue().equalsIgnoreCase(eventType)) {
            updateMessageId(RewardEventMessageEnum.FULL_KYC_COMPLETION.getValue(), referAndReward);
        } else if (OnboardingRewardEnum.ALL_IN_ONE_ACCOUNT_OPEN.getValue().equalsIgnoreCase(eventType)) {
            updateMessageId(WebEngageEventType.ONBOARDING.getValue().toLowerCase(), referAndReward);
        } else if (BbpsRewardEnum.EVENT_TYPE.getValue().equalsIgnoreCase(eventType)) {
            processBbpsTransaction(transactionType, transactionAmount, referAndReward);
        } else if (TpapRewardEnum.UPI.getValue().equalsIgnoreCase(eventType)) {
            updateMessageId(TpapRewardEnum.UPI.getMessageId(), referAndReward);
        } else if (TpapRewardEnum.RUPAY_CC.getValue().equalsIgnoreCase(eventType)) {
            updateMessageId(TpapRewardEnum.RUPAY_CC.getMessageId(), referAndReward);
        } else if (TpapRewardEnum.UPI_REGISTRATION.getValue().equalsIgnoreCase(eventType)) {
            updateMessageId(TpapRewardEnum.UPI_REGISTRATION.getMessageId(), referAndReward);
        } else if (TpapRewardEnum.P2M.getValue().equalsIgnoreCase(eventType)) {
            updateMessageId(TpapRewardEnum.P2M.getMessageId(), referAndReward);
        } else if (TpapRewardEnum.P2P.getValue().equalsIgnoreCase(eventType)) {
            updateMessageId(TpapRewardEnum.P2P.getMessageId(), referAndReward);
        }

    }

    private void processBbpsTransaction(String transactionType, double transactionAmount,
            ReferAndReward referAndReward) {
        Map<String, Object> paymentTypeCriteria = (Map<String, Object>) referAndRewardData.get(StringConstants.BBPS);
        var eligibleAmount = (String) paymentTypeCriteria.get(transactionType);

        if (isCategoryExist(transactionType, paymentTypeCriteria) && isRewardEligibleByAmount(transactionAmount, eligibleAmount)) {
            updateMessageId(transactionType.toLowerCase(), referAndReward);
            return;
        }
        RewardTransactionCount rewardTransactionCount = checkBbpsTransactionCountEligibility(referAndReward.getMobileNumber(), referAndReward.getEventType());
        if (Objects.nonNull(rewardTransactionCount)) {
            updateMessageId(rewardTransactionCount.count().toLowerCase(), referAndReward);
        }
    }

    private void handleBankingTransaction(ReferAndReward referAndReward, String type, Double transactionAmount) {

        if (BankingRewardEnum.PAYEE_ADDITION.getValue().equals(referAndReward.getEventType())) {
            updateMessageId("payeeaddition", referAndReward);
        } else if (BankingRewardEnum.FD_CREATE.getValue().equals(referAndReward.getEventType())) {
            String messageId = getFdTransactionSubType(transactionAmount);
            updateMessageId(messageId,referAndReward);
        } else {
            updateMessageId(type.toLowerCase().substring(0, 4), referAndReward);
        }
    }

    private void updateMessageId(String messageId, ReferAndReward referAndReward) {
        List<RewardTransactionDetail> rewardTransactionDetail = referAndReward.getTransactionDetailList();
        rewardTransactionDetail.stream().filter(rewardDetail ->
                (StringConstants.PROVISIONAL_POINT_STATUS.equalsIgnoreCase(rewardDetail.getPointStatus()) ||
                        StringConstants.ACTIVE_POINT_STATUS.equalsIgnoreCase(rewardDetail.getPointStatus())) &&
                        !StringUtils.hasText(rewardDetail.getRewardMessageId())).forEach(rewardDetail -> {
            RewardTransactionDetail existingTransaction = rewardTransactionDetailRepository.findById(rewardDetail.getId()).orElse(null);

            if (Objects.nonNull(existingTransaction)) {
                existingTransaction.setRewardMessageId(messageId);
                rewardTransactionDetailRepository.save(existingTransaction);
            }
        });
    }

    public void processAndUpdateIsReferAndRewardEligibleFofPayAddition(ReferAndReward referAndReward, boolean status) {

        if (BankingRewardEnum.PAYEE_ADDITION.getValue().equals(referAndReward.getEventType())) {
            rewardTransactionDetailRepository.updateIsReferAndRewardEligibleStatusByRewardId(referAndReward.getId(), status);
        }
    }

    public RewardEventResponse handleDepositeEligibility(Double fdAmount) {

        if (fdAmount == null || fdAmount <= 0) {
            return new RewardEventResponse(false, null, null);
        }
        String transactionSubType = getFdTransactionSubType(fdAmount);

         if(transactionSubType == null) {
            return new RewardEventResponse(false, null, null);
        }

        RewardEligibilityMessage rewardEligibilityMessage =
                getEligibleMessage(transactionSubType, StringConstants.BANK.toLowerCase());

        return new RewardEventResponse(
                true,
                rewardEligibilityMessage.message(),
                rewardEligibilityMessage.title()
        );
    }

    private String getFdTransactionSubType(Double fdAmount) {

        if (fdAmount == null || fdAmount <= 0) {
            return null;
        }

        if (fdAmount < 50000) {
            return BankingRewardEnum.FD_BELOW_50K.getValue();

        } else if (fdAmount < 100000) {
            return BankingRewardEnum.FD_BETWEEN_50_1L.getValue();

        } else if (fdAmount < 200000) {
            return BankingRewardEnum.FD_BETWEEN_1_2L.getValue();

        } else if (fdAmount < 300000) {
            return BankingRewardEnum.FD_BETWEEN_2_3L.getValue();

        } else if (fdAmount < 400000) {
            return BankingRewardEnum.FD_BETWEEN_3_4L.getValue();

        } else if (fdAmount <= 500000) {
            return BankingRewardEnum.FD_BETWEEN_4_5L.getValue();
        }

        return null;
    }
}