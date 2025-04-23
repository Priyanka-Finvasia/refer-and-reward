package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.NbFileUtilityUtils;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;
import com.finvasia.refer.reward.data.enums.BbpsTransactionSubType;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.math.BigDecimal;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

@Service
public class RewardEligibilityService {

    private final PropertiesConfig propertiesConfig;

    private final ReferAndRewardRepository referAndRewardRepository;

    private final LoggerUtils loggerUtils;

    private final Gson gson;

    private  final NbFileUtilityUtils nbFileUtilityUtils;

    Map<String,Object> rewardCriteriaMap;

    public RewardEligibilityService(PropertiesConfig propertiesConfig,
        ReferAndRewardRepository referAndRewardRepository, LoggerUtils loggerUtils,
        Gson gson, NbFileUtilityUtils nbFileUtilityUtils) {
        this.propertiesConfig = propertiesConfig;
        this.referAndRewardRepository = referAndRewardRepository;
        this.loggerUtils = loggerUtils;
        this.gson = gson;
        this.nbFileUtilityUtils = nbFileUtilityUtils;
    }

    public RewardEventResponse checkRewardEligibility(RewardEventRequest rewardEventRequest) {

        if (StringConstants.BBPS.equalsIgnoreCase(rewardEventRequest.getModuleType())) {

          return checkBbpsRewardEligibility(rewardEventRequest);

        }else if(StringConstants.BANK.equalsIgnoreCase(rewardEventRequest.getModuleType())){

           return checkBankRewardEligibility(rewardEventRequest);
        }

        return new RewardEventResponse();
    }

    private RewardEventResponse checkBankRewardEligibility(RewardEventRequest rewardEventRequest) {


            Map<String,String> criteriaMap = (Map<String, String>) rewardCriteriaMap.get(rewardEventRequest.getModuleType());

            double transactionAmount = Objects.nonNull(rewardEventRequest.getTransactionAmount()) ? rewardEventRequest.getTransactionAmount() : 0.0;

            String transactionType = null;

            if(!rewardEventRequest.getTransactionSubType().equalsIgnoreCase(StringConstants.PAYEE_EDITION_EVENT_TYPE)){

                transactionType = rewardEventRequest.getTransactionSubType().toUpperCase()+"_Transfer";

            }

            String eventType = rewardEventRequest.getEventType();

            int totalTransactions = referAndRewardRepository.countTransactionsHavingAmountGreaterThanOrEqual(eventType,transactionType , rewardEventRequest.getMobileNumber(),
                BigDecimal.valueOf(transactionAmount));

            boolean isPayingEdition = StringConstants.PAYEE_EDITION_EVENT_TYPE.equalsIgnoreCase(eventType);

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "isPayingEdition :: {} ",isPayingEdition);

            RewardEventResponse rewardEventResponse = new RewardEventResponse();

            if(!CollectionUtils.isEmpty(criteriaMap)){

                if (totalTransactions == 0 && (isPayingEdition || transactionAmount >= Double.parseDouble(criteriaMap.get(rewardEventRequest.getTransactionSubType())))) {

                    rewardEventResponse.setRewardEligible(true);
                }
            }else{
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "Refer And Reward Criteria File is Empty");
            }

        return rewardEventResponse;
    }

    private RewardEventResponse checkBbpsRewardEligibility(RewardEventRequest rewardEventRequest) {


        String transactionSubType = rewardEventRequest.getTransactionSubType();

        Map<String,Object> paymentTypeCriteria = (Map<String, Object>) rewardCriteriaMap.get(rewardEventRequest.getModuleType());

        boolean isCategoryExist = paymentTypeCriteria.containsKey(transactionSubType);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "isEventTypeEligible :: {}", isCategoryExist);

        if (isCategoryExist) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "transactionSubType :: {}", transactionSubType);

            String eligibleAmount = (String) paymentTypeCriteria.get(transactionSubType);

            double paymentAmountCriteria = getRewardEligibilityAmountByTransactionSubType(transactionSubType,eligibleAmount);

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Criteria for category :: {}: trasaction amount :: {}", transactionSubType, paymentAmountCriteria);

             boolean isEligible = isRewardEligibleByAmount(rewardEventRequest.getTransactionAmount(), paymentAmountCriteria);

            if(isEligible){

               return new RewardEventResponse(true);

            }else{

                loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Eligible By Amount  : {}", isEligible);

            }

        }
        boolean isRewardEligible = checkBbpsTransactionCountEligibility(rewardEventRequest,paymentTypeCriteria);

        return new RewardEventResponse(isRewardEligible);
    }

    private boolean checkBbpsTransactionCountEligibility(RewardEventRequest rewardEventRequest, Map<String, Object> paymentTypeCriteria) {

        int totalTransaction = referAndRewardRepository.getTotalNumberOfTransactionByEventTypeAndTransactionTypeAndMobileNumber(rewardEventRequest.getEventType(), StringConstants.BBPS_TRANSACTION_TYPE, rewardEventRequest.getMobileNumber());

        totalTransaction += 1;

        List<String> transactionCriteria = (List<String>) paymentTypeCriteria.get("BillPayments");

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Transaction count retrieved for reward eligibility: {}", totalTransaction);


        return  transactionCriteria.contains(String.valueOf(totalTransaction));
    }

    private double getRewardEligibilityAmountByTransactionSubType(String transactionSubType, String eligibleAmount) {

        BbpsTransactionSubType bbpsTransactionSubType = BbpsTransactionSubType.fromString(transactionSubType);

        return switch (bbpsTransactionSubType) {

            case CLUB, HOUSING, EDUCATION_FEES, HOSPITAL,INSURANCE -> Double.parseDouble(eligibleAmount);
        };
    }

    private boolean isRewardEligibleByAmount(double amountCriteria, double insuranceCriteria) {
    return amountCriteria >= insuranceCriteria;
    }

    public Map<String,Object> readReferAndRewardFileFromS3() {
        String rewardString = nbFileUtilityUtils.callFileUtilityAndGetFileAsBase64(propertiesConfig.getFileUtilityApiUrl(), propertiesConfig.getReferAndRewardFileUrl());
        byte[] decodedBytes = Base64.getDecoder().decode(rewardString);
        String decodedString = new String(decodedBytes);
      return gson.fromJson(decodedString, new TypeToken<Map<String, Object>>(){}.getType());
    }
}


