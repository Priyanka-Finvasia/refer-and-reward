package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;
import com.finvasia.refer.reward.data.enums.BbpsTransactionSubType;
import com.finvasia.refer.reward.data.enums.TransactionSubType;
import java.math.BigDecimal;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class ReferAndRewardInternalApiService {

    private final PropertiesConfig propertiesConfig;

    private final ReferAndRewardRepository referAndRewardRepository;

    private final LoggerUtils loggerUtils;

    public ReferAndRewardInternalApiService(PropertiesConfig propertiesConfig,
        ReferAndRewardRepository referAndRewardRepository, LoggerUtils loggerUtils) {
        this.propertiesConfig = propertiesConfig;
        this.referAndRewardRepository = referAndRewardRepository;
        this.loggerUtils = loggerUtils;
    }

    public RewardEventResponse checkRewardEligibility(RewardEventRequest rewardEventRequest) {
        RewardEventResponse rewardEventResponse = new RewardEventResponse();
        if (StringConstants.BBPS.equalsIgnoreCase(rewardEventRequest.getModuleType())) {

            checkBbpsRewardEligibility(rewardEventRequest, rewardEventResponse);

        }else if(StringConstants.BANK.equalsIgnoreCase(rewardEventRequest.getModuleType())){

            checkBankRewardEligibility(rewardEventRequest, rewardEventResponse);
        }

        return rewardEventResponse;
    }

    private void checkBankRewardEligibility(RewardEventRequest rewardEventRequest,
        RewardEventResponse rewardEventResponse) {


        String transactionSubTypeStr = rewardEventRequest.getTransactionSubType();

        String eventType = rewardEventRequest.getEventType();

        String mobileNumber = rewardEventRequest.getMobileNumber();

        TransactionSubType.fromString(transactionSubTypeStr).ifPresent(transactionSubType -> {

            double subtypeCriteria = transactionSubType.getCriteria(propertiesConfig);

            double transactionAmount = Objects.nonNull(rewardEventRequest.getTransactionAmount()) ? rewardEventRequest.getTransactionAmount() : 0.0;

            String transactionType = null;
            if(!rewardEventRequest.getTransactionSubType().equalsIgnoreCase("Payee_addition")){
                transactionType = rewardEventRequest.getTransactionSubType().toUpperCase()+"_Transfer";
            }

            int totalTransactions = referAndRewardRepository.countTransactionsWithAmountGreaterThanOrEqual(eventType,transactionType ,mobileNumber,
                BigDecimal.valueOf(transactionAmount));

            boolean isPayingEdition = StringConstants.PAYEE_EDITION_EVENT_TYPE.equalsIgnoreCase(eventType);

            if (totalTransactions == 0 && (isPayingEdition || transactionAmount >= subtypeCriteria)) {

                rewardEventResponse.setRewardEligible(true);
            }
        });
    }

    private void checkBbpsRewardEligibility(RewardEventRequest rewardEventRequest,
        RewardEventResponse rewardEventResponse) {
        String eventType = rewardEventRequest.getEventType();
        String transactionSubType = rewardEventRequest.getTransactionSubType();

        String mobileNumber = rewardEventRequest.getMobileNumber();

        double transactionAmount = rewardEventRequest.getTransactionAmount();
        boolean isSubTypeEligible = propertiesConfig.getReferAndRewardBillPaymentCategoryType().contains(transactionSubType);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "isEventTypeEligible :: {}", isSubTypeEligible);

        if (isSubTypeEligible) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "transactionSubType :: {}", transactionSubType);

            double criteria = getCriteriaBySubType(transactionSubType);

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Criteria for category :: {}: trasaction amount :: {}", transactionSubType, criteria);

            setRewardIneligiblesIfMatchCriteria(transactionAmount, criteria, rewardEventResponse);
            checkRewardEligibilityWithBbpsCountCriteria(eventType,mobileNumber,rewardEventResponse);
        } else {
           checkRewardEligibilityWithBbpsCountCriteria(eventType,mobileNumber,rewardEventResponse);
        }
    }

    private void checkRewardEligibilityWithBbpsCountCriteria(String eventType, String mobileNumber,
        RewardEventResponse rewardEventResponse) {
        int totalTransaction = referAndRewardRepository.getTotalNumberOfTransactionByEventTypeAndTransactionTypeAndMobileNumber(eventType, StringConstants.BBPS_TRANSACTION_TYPE, mobileNumber);

        totalTransaction += 1;

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Total Transaction Count for {}: {}", mobileNumber, totalTransaction);

        if (propertiesConfig.getReferAndRewardBillPaymentTransactionCriteria().contains(totalTransaction+"")) {

            rewardEventResponse.setRewardEligible(true);

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "User eligible via transaction count rule.");
        }
    }

    private double getCriteriaBySubType(String transactionSubType) {
        BbpsTransactionSubType bbpsTransactionSubType = BbpsTransactionSubType.fromString(transactionSubType);

        return switch (bbpsTransactionSubType) {
            case INSURANCE -> Double.parseDouble(propertiesConfig.getRewardBillPaymentInsuranceAmountCritea());
            case CLUB, HOUSING, EDUCATION_FEES, HOSPITAL -> Double.parseDouble(propertiesConfig.getRewardBillPaymentAmountCriteria());
        };
    }

    private void setRewardIneligiblesIfMatchCriteria(double amountCriteria, double insuranceCriteria,RewardEventResponse rewardEventResponse) {
        if (amountCriteria >= insuranceCriteria) {
            rewardEventResponse.setRewardEligible(true);
        }
    }
}


