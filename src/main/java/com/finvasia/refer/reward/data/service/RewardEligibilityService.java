package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.NbFileUtilityUtils;
import com.finvasia.nbauth.service.AuthS3Service;
import com.finvasia.nbdb.entity.User;
import com.finvasia.nbdb.entity.UserUpiTransactions;
import com.finvasia.nbdb.enums.UpiJourneyStatus;
import com.finvasia.nbdb.model.ReferAndReward.P2PAndP2MCount;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.UserRepository;
import com.finvasia.nbdb.repository.UserUpiTransactionsRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;
import com.finvasia.refer.reward.data.util.Converter;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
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
    private UserRepository userRepository;
    private UserUpiTransactionsRepository userUpiTransactionsRepository;
    private final AuthS3Service authS3Service;
    private final Gson defaultGson;

    public RewardEligibilityService( ReferAndRewardRepository referAndRewardRepository, LoggerUtils loggerUtils,@Qualifier("referAndRewardData") Map<String, Object> referAndRewardData,
        NbFileUtilityUtils nbFileUtilityUtils, PropertiesConfig propertiesConfig,
        Converter convertUtils, UserRepository userRepository, UserUpiTransactionsRepository userUpiTransactionsRepository, AuthS3Service authS3Service,
                                     Gson defaultGson) {

        this.referAndRewardRepository = referAndRewardRepository;
        this.loggerUtils = loggerUtils;

        this.referAndRewardData = referAndRewardData;
        this.nbFileUtilityUtils = nbFileUtilityUtils;
        this.propertiesConfig = propertiesConfig;

        this.convertUtils = convertUtils;
        this.userRepository = userRepository;
        this.userUpiTransactionsRepository = userUpiTransactionsRepository;
        this.authS3Service = authS3Service;
        this.defaultGson=defaultGson;
    }

    public RewardEventResponse checkRewardEligibility(RewardEventRequest rewardEventRequest) throws ValidationException {

        if (StringConstants.BBPS.equalsIgnoreCase(rewardEventRequest.getModuleType())) {

          return checkBbpsRewardEligibility(rewardEventRequest);

        }else if(StringConstants.BANK.equalsIgnoreCase(rewardEventRequest.getModuleType())){

           return checkBankRewardEligibility(rewardEventRequest);

        }else if(StringConstants.ONBOARDING.equalsIgnoreCase(rewardEventRequest.getModuleType())){

            return checkOnboardRewardEligibility(rewardEventRequest);
        }
        else if(StringConstants.TPAP.equalsIgnoreCase(rewardEventRequest.getModuleType())){
            return checkTpapRewardEligibility(rewardEventRequest);
        }

        return new RewardEventResponse();
    }

    private RewardEventResponse checkOnboardRewardEligibility(RewardEventRequest rewardEventRequest) {

        int isRewardEligible = referAndRewardRepository.countByEventTypeAndMobileNumber(rewardEventRequest.getEventType(),rewardEventRequest.getMobileNumber());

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

    private RewardEventResponse checkTpapRewardEligibility(RewardEventRequest rewardEventRequest) throws ValidationException {
        Optional<User> user =userRepository.findByMobileNumber(rewardEventRequest.getMobileNumber());
        if(user==null || user.isEmpty())
        {
            throw new ValidationException("user not found", String.valueOf(user.get().getId()));
        }
        else {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime startOfMonth = now.withDayOfMonth(1).with(LocalTime.MIN);
            if (rewardEventRequest.getEventType().equalsIgnoreCase("Successful UPI registration")) {
                String upiJourneyStatus = user.get().getUpiJourneyStatus();
                if (upiJourneyStatus.equals(UpiJourneyStatus.DE_REGISTERED.getStatus()) ||
                        upiJourneyStatus.equals(UpiJourneyStatus.COMPLETED.getStatus())) {
                    return new RewardEventResponse(false);
                }
            } else if (rewardEventRequest.getTransactionAmount() >= 500) {

                long count = referAndRewardRepository.countHighValueTxnsMonthly(user.get().getId(), startOfMonth, now);
                long totaltransactions = count + 1;
                if (totaltransactions == 3) {
                    return new RewardEventResponse(true);
                }
            } else if (rewardEventRequest.getTransactionType().equalsIgnoreCase("P2P") || rewardEventRequest.getTransactionType().equalsIgnoreCase("P2M")) {
                P2PAndP2MCount txnCounts=referAndRewardRepository.countP2PAndP2MThisMonth(user.get().getId(), now,startOfMonth);
                long updatedP2pCount = txnCounts.getP2pCount();
                long updatedP2mCount = txnCounts.getP2mCount();

                String transactionType = rewardEventRequest.getTransactionType();

                if (transactionType.equalsIgnoreCase("P2P")) {
                    updatedP2pCount += 1;
                } else {
                    updatedP2mCount += 1;
                }

                if ((updatedP2pCount == 3 && updatedP2mCount == 2) ||
                        (updatedP2pCount == 2 && updatedP2mCount == 3)) {
                    return new RewardEventResponse(true);
                }
            } else {
                int totalTransaction = referAndRewardRepository.countByEventTypeAndTransactionTypeAndMobileNumber(rewardEventRequest.getEventType(), rewardEventRequest.getTransactionType(), rewardEventRequest.getMobileNumber());

                String transactionCountMasterS3FilePath = propertiesConfig.referAndRewardFileUrl;
                String fileContent = authS3Service.readDataFromS3(transactionCountMasterS3FilePath);

                loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "R&RS3Service :: prepareMasterData :: transactionCount-master fileContent length :: {}", fileContent.length());

                List<Integer> transactionCountMasterList = defaultGson.fromJson(fileContent, new TypeToken<List<Integer>>() {
                }.getType());
                int finalTransactionCount = totalTransaction + 1;
                if (transactionCountMasterList.contains(finalTransactionCount)) {
                    return new RewardEventResponse(true);
                }
            }
            long count = referAndRewardRepository.count7thTransactionMonthly(user.get().getId(), startOfMonth, now);
            long totalCount = count + 1;

            if (totalCount == 7) {
                return new RewardEventResponse(true);
            }


        }
        return new RewardEventResponse(true);
    }
}