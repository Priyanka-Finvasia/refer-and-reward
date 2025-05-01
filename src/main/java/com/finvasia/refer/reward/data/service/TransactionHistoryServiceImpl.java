package com.finvasia.refer.reward.data.service;

import static com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum.HMAC_EXCEPTION_SIGNATURE;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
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
import com.google.gson.Gson;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
public class TransactionHistoryServiceImpl implements TransactionHistoryService{

    private final EncryptDecryptUtil encryptDecryptUtil;
    private final Converter converter;
    private final PropertiesConfig propertiesConfig;
    private final LoggerUtils loggerUtils;
    private final RestUtils restUtils;
    private final Gson gson;
    private final UserProfile userProfile;
    public TransactionHistoryServiceImpl(EncryptDecryptUtil encryptDecryptUtil, Converter converter,
        PropertiesConfig propertiesConfig, LoggerUtils loggerUtils, RestUtils restUtils, Gson gson,
        UserProfile userProfile) {
        this.encryptDecryptUtil = encryptDecryptUtil;

        this.converter = converter;
        this.propertiesConfig = propertiesConfig;
        this.loggerUtils = loggerUtils;
        this.restUtils = restUtils;
        this.gson = gson;
        this.userProfile = userProfile;
    }

    @Override
    public RewardTransactionHistory getTransactionHistory(TransactionHistoryRequest transactionHistoryRequest, HttpServletRequest httpServletRequest) {

        String payload = "";
        String signAuth = converter.generateHmacSignature(payload,propertiesConfig.getSsoAccessTokenApiUrl(),HttpMethod.POST.toString());
        String clientId = propertiesConfig.getSsoTokenClientId();

        HttpHeaders headers = new HttpHeaders();
        headers.set(StringConstants.CLIENT_ID,clientId);
        headers.set(StringConstants.SIGN_AUTH, signAuth);

        HttpEntity<String> entity = new HttpEntity<>(headers);

         String response = restUtils.callRestApi(HttpMethod.POST, propertiesConfig.getSsoAccessTokenApiUrl(),headers, entity,ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR);

        String decryptedData = encryptDecryptUtil.decryptionSsoResponse(response,propertiesConfig.getSsoResponseEncryptionKey().getBytes());
        Map<String,Object> responseMap = gson.fromJson(decryptedData,Map.class);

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

        TransactionHistoryResponse transactionHistoryResponse = gson.fromJson(decryptionSsoResponse,TransactionHistoryResponse.class);
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "transactionHistoryResponse : {}", transactionHistoryResponse);

        RewardTransactionHistory rewardTransactionHistory = new RewardTransactionHistory();
        //TO DO
        rewardTransactionHistory.setCashBackList(Collections.emptyList());
        if(Objects.nonNull(transactionHistoryResponse) && transactionHistoryResponse.isSuccess()){

            List<StatementResponse> statementResponseList = transactionHistoryResponse.getStatementResponses().stream().map(statement ->{
                    statement.setTransactionDate(DateTimeUtils.convertTimeStampToLocalDateTime(statement.getTimestamp())); return statement;
                }).toList();

            if(!CollectionUtils.isEmpty(statementResponseList)){
                rewardTransactionHistory.setBoostList(statementResponseList);
                return rewardTransactionHistory;
            }
            rewardTransactionHistory.setBoostList(Collections.emptyList());
        }

        return rewardTransactionHistory;
    }

    private String getStatementApiUrl(TransactionHistoryRequest transactionHistoryRequest) {
        String baseApiUrl =  propertiesConfig.getStatementApiUrl().replace(StringConstants.USER_ID,userProfile.getMobileNumber());

            boolean hasStartDate = StringUtils.hasText(transactionHistoryRequest.getStartDate());
            boolean hasEndDate = StringUtils.hasText(transactionHistoryRequest.getEndDate());

            if(hasStartDate || hasEndDate){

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
