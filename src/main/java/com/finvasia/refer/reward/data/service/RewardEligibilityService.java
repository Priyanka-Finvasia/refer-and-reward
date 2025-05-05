package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.NbFileUtilityUtils;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;
import com.finvasia.refer.reward.data.util.Converter;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.math.BigDecimal;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

@Service
public class RewardEligibilityService {


    private final ReferAndRewardRepository referAndRewardRepository;

    private final LoggerUtils loggerUtils;
    private Map<String, Object> referAndRewardData;

    private final NbFileUtilityUtils nbFileUtilityUtils;
    private final PropertiesConfig propertiesConfig;
    private final Converter convertUtils;

    public RewardEligibilityService( ReferAndRewardRepository referAndRewardRepository, LoggerUtils loggerUtils,@Qualifier("referAndRewardData") Map<String, Object> referAndRewardData,
        NbFileUtilityUtils nbFileUtilityUtils, Gson gson, PropertiesConfig propertiesConfig,
        Converter convertUtils) {

        this.referAndRewardRepository = referAndRewardRepository;
        this.loggerUtils = loggerUtils;

        this.referAndRewardData = referAndRewardData;
        this.nbFileUtilityUtils = nbFileUtilityUtils;
        this.propertiesConfig = propertiesConfig;

        this.convertUtils = convertUtils;
    }

    public RewardEventResponse checkRewardEligibility(RewardEventRequest rewardEventRequest) {

        if (StringConstants.BBPS.equalsIgnoreCase(rewardEventRequest.getModuleType())) {

          return checkBbpsRewardEligibility(rewardEventRequest);

        }else if(StringConstants.BANK.equalsIgnoreCase(rewardEventRequest.getModuleType())){

           return checkBankRewardEligibility(rewardEventRequest);

        }else if(StringConstants.ONBOARDING.equalsIgnoreCase(rewardEventRequest.getModuleType())){

            return checkOnboardRewardEligibility(rewardEventRequest);
        }

        return new RewardEventResponse();
    }

    private RewardEventResponse checkOnboardRewardEligibility(RewardEventRequest rewardEventRequest) {

        int isRewardEligible = referAndRewardRepository.countByEventTypeAndMobileNumber(rewardEventRequest.getMobileNumber(),rewardEventRequest.getEventType());

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "isRewardEligible: {} ",isRewardEligible);

        RewardEventResponse rewardEventResponse = new RewardEventResponse();
        if(isRewardEligible>0){

            rewardEventResponse.setRewardEligible(true);
        }
        return rewardEventResponse;
    }

    private RewardEventResponse checkBankRewardEligibility(RewardEventRequest rewardEventRequest) {


            Map<String,String> criteriaMap = (Map<String, String>) referAndRewardData.get(rewardEventRequest.getModuleType());

            double transactionAmount = Optional.ofNullable(rewardEventRequest.getTransactionAmount()).orElse(0.0);

            String transactionType = null;

            if(!rewardEventRequest.getTransactionSubType().equalsIgnoreCase(StringConstants.PAYEE_EDITION_EVENT_TYPE)){

                transactionType = rewardEventRequest.getTransactionSubType();

            }
            String eventType = rewardEventRequest.getEventType();

            int totalTransactions = referAndRewardRepository.countTransactionsHavingAmountGreaterThanOrEqual(eventType,transactionType , rewardEventRequest.getMobileNumber(),
                BigDecimal.valueOf(transactionAmount));

            boolean isPayingEdition = StringConstants.PAYEE_EDITION_EVENT_TYPE.equalsIgnoreCase(eventType);

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "isPayingEdition: {} ",isPayingEdition);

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

        Map<String,Object> paymentTypeCriteria = (Map<String, Object>) referAndRewardData.get(rewardEventRequest.getModuleType());

        if(CollectionUtils.isEmpty(paymentTypeCriteria)){

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Record Found in Refer And Reward S3 File");

            return new RewardEventResponse(false);
        }
        boolean isCategoryExist = paymentTypeCriteria.containsKey(transactionSubType);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "isCategoryExist: {}", isCategoryExist);

        if (isCategoryExist) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "transactionSubType: {}", transactionSubType);

            String eligibleAmount = (String) paymentTypeCriteria.get(transactionSubType);

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Criteria for category: {}  | transaction amount: {}", transactionSubType, eligibleAmount);

             boolean isEligible = isRewardEligibleByAmount(rewardEventRequest.getTransactionAmount(), eligibleAmount);

            if(isEligible){

               return new RewardEventResponse(true);

            }else{

                loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Eligible By Amount ");

            }

        }
        boolean isRewardEligible = checkBbpsTransactionCountEligibility(rewardEventRequest,paymentTypeCriteria);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "isRewardEligible by TransactionCount: {} ",isRewardEligible);

        return new RewardEventResponse(isRewardEligible);
    }

    private boolean checkBbpsTransactionCountEligibility(RewardEventRequest rewardEventRequest, Map<String, Object> paymentTypeCriteria) {

        int totalTransaction = referAndRewardRepository.countByEventTypeAndTransactionTypeAndMobileNumber(rewardEventRequest.getEventType(), StringConstants.BBPS_TRANSACTION_TYPE, rewardEventRequest.getMobileNumber());

        List<String> transactionCriteria = (List<String>) paymentTypeCriteria.get("BillPayments");

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Total Transaction : {}", totalTransaction);


        return  transactionCriteria.contains(String.valueOf(totalTransaction));
    }

    private boolean isRewardEligibleByAmount(double amountCriteria, String eligibleAmount) {

    return amountCriteria >= Double.parseDouble(eligibleAmount);

    }

    public void refreshRewardFile() {
        String rewardString = nbFileUtilityUtils.callFileUtilityAndGetFileAsBase64( propertiesConfig.getFileUtilityApiUrl(),  propertiesConfig.getReferAndRewardFileUrl() );
        byte[] decodedBytes = Base64.getDecoder().decode(rewardString);
        String decodedString = new String(decodedBytes);
        referAndRewardData =  convertUtils.convertStringToJson(decodedString);
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "file Data : {}", referAndRewardData);
    }
}