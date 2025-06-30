package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.NbFileUtilityUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbauth.service.AuthS3Service;
import com.finvasia.nbdb.entity.User;
import com.finvasia.nbdb.enums.UpiJourneyStatus;
import com.finvasia.nbdb.model.ReferAndReward.P2PAndP2MCount;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.nbdb.repository.UserRepository;
import com.finvasia.nbdb.repository.UserUpiTransactionsRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;
import com.finvasia.refer.reward.data.util.Converter;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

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

    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;

    public RewardEligibilityService( ReferAndRewardRepository referAndRewardRepository, LoggerUtils loggerUtils,@Qualifier("referAndRewardData") Map<String, Object> referAndRewardData,
        NbFileUtilityUtils nbFileUtilityUtils, PropertiesConfig propertiesConfig,
        Converter convertUtils, UserRepository userRepository, UserUpiTransactionsRepository userUpiTransactionsRepository, AuthS3Service authS3Service,
                                     Gson defaultGson,RewardTransactionDetailRepository rewardTransactionDetailRepository) {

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
        else if(StringConstants.TPAP.equalsIgnoreCase(rewardEventRequest.getModuleType())){
            return checkTpapRewardEligibility(rewardEventRequest);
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

    private RewardEventResponse checkTpapRewardEligibility( RewardEventRequest rewardEventRequest) throws ValidationException {
        ReferAndReward referAndReward = referAndRewardRepository.findByEventTypeAndMobileNumber(rewardEventRequest.getEventType(),rewardEventRequest.getMobileNumber()).orElse(null);

        User user = userRepository.findByMobileNumber(referAndReward.getMobileNumber())
                .orElseThrow(() -> new ValidationException("user not found", referAndReward.getMobileNumber()));

        LocalDateTime now = LocalDateTime.now();
        Date startDate = Date.from(now.withDayOfMonth(1).with(LocalTime.MIN).atZone(ZoneId.systemDefault()).toInstant());
        Date endDate = Date.from(now.atZone(ZoneId.systemDefault()).toInstant());

        String eventType = referAndReward.getEventType();
        String transactionType = rewardEventRequest.getTransactionType();
        long rewardId = referAndReward.getId();


        if ("Successful UPI registration".equalsIgnoreCase(eventType)) {
            String upiStatus = user.getUpiJourneyStatus();
            if (!UpiJourneyStatus.DE_REGISTERED.getStatus().equals(upiStatus) ||
                    !UpiJourneyStatus.COMPLETED.getStatus().equals(upiStatus)) {
                return new RewardEventResponse(true);
            }
        }

        boolean isP2POrP2M = "P2P".equalsIgnoreCase(transactionType) || "P2M".equalsIgnoreCase(transactionType);
        boolean isHighValue = rewardEventRequest.getTransactionAmount() >= 500;

        if (isP2POrP2M || isHighValue) {
            int totalTxn = rewardTransactionDetailRepository.countByRewardIdAndTransactionType(rewardId, transactionType);
            P2PAndP2MCount txnCounts = rewardTransactionDetailRepository.countP2PAndP2MThisMonth(rewardId, startDate, endDate);
            long highValueTxnCount = rewardTransactionDetailRepository.countHighValueTxnsMonthly(rewardId, startDate, endDate);
            long monthlyTxnCount = rewardTransactionDetailRepository.count7thTransactionMonthly(rewardId, startDate, endDate);

            JsonObject transactionCountMaster = readFileFromS3AndConvertToSpecificObject(propertiesConfig.getReferAndRewardFileUrl(),JsonObject.class);
            JsonObject eligibility = transactionCountMaster.get("TPAP").getAsJsonObject();

            if (totalTxn == eligibility.get("firstP2PAndP2MTransaction").getAsInt()) {
                return new RewardEventResponse(true);
            }

            boolean comboEligible =
                    (txnCounts.getP2pCount() == 3 && txnCounts.getP2mCount() == 2) ||
                            (txnCounts.getP2pCount() == 2 && txnCounts.getP2mCount() == 3);

            if (comboEligible || highValueTxnCount == eligibility.get("threeHighValueTransactions").getAsLong()) {
                return new RewardEventResponse(true);
            }

            if (monthlyTxnCount == eligibility.get("seventMonthlyUpiTransaction").getAsLong()) {
                return new RewardEventResponse(true);
            }
        }

        return new RewardEventResponse(false);
    }

    public <T> T readFileFromS3AndConvertToSpecificObject(String filePath, Type type) {
        String fileContentJsonString = authS3Service.readDataFromS3(filePath);

        if (StringUtils.hasText(fileContentJsonString)) {
            return defaultGson.fromJson(fileContentJsonString, type);
        }

        return null;
    }
}