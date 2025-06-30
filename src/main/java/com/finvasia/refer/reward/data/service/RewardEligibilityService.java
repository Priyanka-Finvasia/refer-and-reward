package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.NbFileUtilityUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;
import com.finvasia.refer.reward.data.util.Converter;

import java.math.BigDecimal;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.xml.bind.ValidationException;

@Service
public class RewardEligibilityService {


    private final ReferAndRewardRepository referAndRewardRepository;

    private final LoggerUtils loggerUtils;

    private Map<String, Object> referAndRewardData;

    private final NbFileUtilityUtils nbFileUtilityUtils;

    private final PropertiesConfig propertiesConfig;

    private final Converter convertUtils;

    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;

    public RewardEligibilityService( ReferAndRewardRepository referAndRewardRepository, LoggerUtils loggerUtils,@Qualifier("referAndRewardData") Map<String, Object> referAndRewardData,
        NbFileUtilityUtils nbFileUtilityUtils, PropertiesConfig propertiesConfig,
        Converter convertUtils,RewardTransactionDetailRepository rewardTransactionDetailRepository) {

        this.referAndRewardRepository = referAndRewardRepository;
        this.loggerUtils = loggerUtils;
        this.referAndRewardData = referAndRewardData;
        this.nbFileUtilityUtils = nbFileUtilityUtils;
        this.propertiesConfig = propertiesConfig;
        this.convertUtils = convertUtils;
        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
    }

    public RewardEventResponse checkRewardEligibility(RewardEventRequest rewardEventRequest) throws ValidationException {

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

        var isRewardEligible = referAndRewardRepository.countByEventTypeAndMobileNumber(rewardEventRequest.getEventType(),rewardEventRequest.getMobileNumber());

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "isRewardEligible: {} ",isRewardEligible);

        RewardEventResponse rewardEventResponse = new RewardEventResponse();
        if(isRewardEligible>0){

            rewardEventResponse.setRewardEligible(true);
        }
        return rewardEventResponse;
    }

    private RewardEventResponse checkBankRewardEligibility(RewardEventRequest rewardEventRequest) {


            Map<String,String> criteriaMap = (Map<String, String>) referAndRewardData.get(rewardEventRequest.getModuleType());

        double transactionAmount = Optional.of(rewardEventRequest.getTransactionAmount())
            .orElse(0.0);

            String transactionType = null;

            if(!rewardEventRequest.getTransactionSubType().equalsIgnoreCase(StringConstants.PAYEE_EDITION_EVENT_TYPE)){

                transactionType = rewardEventRequest.getTransactionSubType();

            }
            String eventType = rewardEventRequest.getEventType();

        ReferAndReward  referAndReward = referAndRewardRepository.findByEventTypeAndMobileNumber(eventType,rewardEventRequest.getMobileNumber()).orElse(null);

            if(Objects.isNull(referAndReward)){

                return null;
            }

            int totalTransactions = rewardTransactionDetailRepository.countByRewardAndTransactionSubTypeAndTransactionAmountGreaterThanEqual(referAndReward,transactionType,
                BigDecimal.valueOf(transactionAmount));

            boolean isPayingEdition = StringConstants.PAYEE_EDITION_EVENT_TYPE.equalsIgnoreCase(eventType);

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "isPayingEdition: {} ",isPayingEdition);

        RewardEventResponse rewardEventResponse = new RewardEventResponse();

            if(!CollectionUtils.isEmpty(criteriaMap)){
                String transactionSubTypeAmount = criteriaMap.get(rewardEventRequest.getTransactionSubType());
                if (totalTransactions == 0 && (isPayingEdition || transactionAmount >= Double.parseDouble(transactionSubTypeAmount))) {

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

            var eligibleAmount = (String) paymentTypeCriteria.get(transactionSubType);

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

        ReferAndReward referAndReward = referAndRewardRepository.findByEventTypeAndMobileNumber(rewardEventRequest.getEventType(),rewardEventRequest.getMobileNumber()).orElse(null);

        if(Objects.isNull(referAndReward)){

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Found By EventType : {} |  and Mobile Number  : {}", rewardEventRequest.getEventType(),rewardEventRequest.getMobileNumber());

            return false;
        }

        int totalTransaction = rewardTransactionDetailRepository.countByRewardIdAndTransactionType(referAndReward.getId(), StringConstants.BBPS_TRANSACTION_TYPE);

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