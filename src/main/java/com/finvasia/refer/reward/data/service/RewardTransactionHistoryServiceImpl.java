package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardTransactionHistory;
import com.finvasia.refer.reward.data.dto.StatementResponse;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import com.finvasia.refer.reward.data.dto.TransactionHistoryResponse;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.finvasia.refer.reward.data.util.ValidationUtil;
import com.google.gson.Gson;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
public class RewardTransactionHistoryServiceImpl implements RewardTransactionHistoryService {

    private final EncryptDecryptUtil encryptDecryptUtil;
    private final Converter converter;
    private final PropertiesConfig propertiesConfig;
    private final LoggerUtils loggerUtils;
    private final RestUtils restUtils;
    private final UserProfile userProfile;
    private final ValidationUtil validationUtil;
    private final Converter converterUtil;
    private final HmacSignatureService hmacSignatureService;
    public RewardTransactionHistoryServiceImpl(EncryptDecryptUtil encryptDecryptUtil, Converter converter,
        PropertiesConfig propertiesConfig, LoggerUtils loggerUtils, RestUtils restUtils,
        UserProfile userProfile, ValidationUtil validationUtil, Converter converterUtil,
        HmacSignatureService hmacSignatureService) {
        this.encryptDecryptUtil = encryptDecryptUtil;

        this.converter = converter;
        this.propertiesConfig = propertiesConfig;
        this.loggerUtils = loggerUtils;
        this.restUtils = restUtils;

        this.userProfile = userProfile;
        this.validationUtil = validationUtil;
        this.converterUtil = converterUtil;
        this.hmacSignatureService = hmacSignatureService;
    }

    @Override
    public RewardTransactionHistory getRewardTransactionHistory(TransactionHistoryRequest transactionHistoryRequest, HttpServletRequest httpServletRequest) {

        validationUtil.validateTransactionHistoryRequestData(transactionHistoryRequest);

        String payload = "";
        String nonce = UUID.randomUUID().toString();
        long unixTimestamp = Instant.now().getEpochSecond(); // Unix time

        String signAuth = hmacSignatureService.generateHmacSignature(
            HttpMethod.POST.toString(), nonce, unixTimestamp, propertiesConfig.getSsoAccessTokenApiUrl(), StringConstants.PAYLOAD
        );
        String clientId = propertiesConfig.getSsoTokenClientId();

        HttpHeaders headers = new HttpHeaders();
        headers.set(StringConstants.CLIENT_ID,clientId);
        headers.set(StringConstants.SIGN_AUTH, signAuth);

        HttpEntity<String> entity = new HttpEntity<>(headers);

         String response = restUtils.callRestApi(HttpMethod.POST, propertiesConfig.getSsoAccessTokenApiUrl(),headers, entity,ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR);

        String decryptedData = encryptDecryptUtil.decryptionSsoResponse(response,propertiesConfig.getSsoResponseEncryptionKey().getBytes());
        Map<String,Object> responseMap =  converterUtil.convertStringToJson(decryptedData);

        String apiUrl = getStatementApiUrl(transactionHistoryRequest);
        Map<String,Object> dataMap = (Map<String, Object>) responseMap.get("Data");

        String accessToken = (String) dataMap.get(StringConstants.ACCESS_TOKEN);
       String statementAuth = converter.generateHmacSignature(payload,apiUrl,HttpMethod.GET.toString());

       String encryptedRequest = encryptDecryptUtil.encryptionSsoRequest("",propertiesConfig.getSsoResponseEncryptionKey().getBytes());
        String userIpAddress = converter.getUserIpAddrress(httpServletRequest);

        HttpHeaders headersBalance = new HttpHeaders();
        headersBalance.set(StringConstants.CLIENT_ID, clientId);
        headersBalance.set(StringConstants.SIGN_AUTH, statementAuth);
        headersBalance.set("Authorization", "Bearer " + accessToken);
        headersBalance.add("user_ip", userIpAddress);

        HttpEntity<String> httpEntity = new HttpEntity<>(encryptedRequest, headersBalance);

        String statementResponse = restUtils.callRestApi(HttpMethod.GET, apiUrl,httpEntity.getHeaders(), httpEntity,ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR);

        String decryptionSsoResponse = encryptDecryptUtil.decryptionSsoResponse(statementResponse,propertiesConfig.getSsoResponseEncryptionKey().getBytes());
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "statement decrypted response: {}", decryptionSsoResponse);

        TransactionHistoryResponse transactionHistoryResponse = converterUtil.convertJsonToObject(decryptionSsoResponse,TransactionHistoryResponse.class);
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "transactionHistoryResponse : {}", transactionHistoryResponse);

        RewardTransactionHistory rewardTransactionHistory = new RewardTransactionHistory();
        //TO DO
        rewardTransactionHistory.setCashBackList(Collections.emptyList());
        if(Objects.nonNull(transactionHistoryResponse) && transactionHistoryResponse.isSuccess()){

            List<StatementResponse> statementResponseList = transactionHistoryResponse.getStatementResponses().stream().map(statement ->{
                    statement.setTransactionDate(DateTimeUtils.convertTimeStampToLocalDateTime(statement.getTimestamp()));
                    statement.setTimestamp(null);
                    return statement;
                }).toList();

            if(!CollectionUtils.isEmpty(statementResponseList)){
                rewardTransactionHistory.setBoostList(statementResponseList);
                return rewardTransactionHistory;
            }
        }
        rewardTransactionHistory.setBoostList(Collections.emptyList());
        return rewardTransactionHistory;
    }




    String getStatementApiUrl(TransactionHistoryRequest transactionHistoryRequest) {
        String baseApiUrl =  propertiesConfig.getStatementApiUrl().replace(StringConstants.USER_ID,userProfile.getMobileNumber());

            boolean hasStartDate = StringUtils.hasText(transactionHistoryRequest.getStartDate());
            boolean hasEndDate = StringUtils.hasText(transactionHistoryRequest.getEndDate());

            if(hasStartDate && hasEndDate){
            String startDateTimeStamp = DateTimeUtils.convertStringDateToTimeStamp(transactionHistoryRequest.getStartDate());

            String endDateTimeStamp = DateTimeUtils.convertStringDateToTimeStamp(transactionHistoryRequest.getEndDate());

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "converted startDateTimeStamp : {} and endDateTimeStamp :: {} ", startDateTimeStamp,endDateTimeStamp);

            StringBuilder apiUrlBuilder = new StringBuilder(baseApiUrl).append("?");

            String statementByDateApiUrl = apiUrlBuilder.append("start=").append(startDateTimeStamp).append("&end=").append(endDateTimeStamp).append("&offset=").append(transactionHistoryRequest.getPageNumber()).append("&limit=").append(transactionHistoryRequest.getPageSize()).toString();

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "statementByDateApiUrl :: {} } ", statementByDateApiUrl);

            return statementByDateApiUrl;
        }
        return baseApiUrl;
    }
}
