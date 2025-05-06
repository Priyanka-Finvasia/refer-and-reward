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

    private final HmacSignatureService hmacSignatureService;
    private final Gson gson;
    public RewardTransactionHistoryServiceImpl(EncryptDecryptUtil encryptDecryptUtil, Converter converter,
        PropertiesConfig propertiesConfig, LoggerUtils loggerUtils, RestUtils restUtils,
        UserProfile userProfile, ValidationUtil validationUtil,
        HmacSignatureService hmacSignatureService, Gson gson) {
        this.encryptDecryptUtil = encryptDecryptUtil;

        this.converter = converter;
        this.propertiesConfig = propertiesConfig;
        this.loggerUtils = loggerUtils;
        this.restUtils = restUtils;

        this.userProfile = userProfile;
        this.validationUtil = validationUtil;

        this.hmacSignatureService = hmacSignatureService;
        this.gson = gson;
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
        String accessToken = hmacSignatureService.getAccessToken(signAuth);

        String apiUrl = getStatementApiUrl(transactionHistoryRequest);
       String statementAuth = converter.generateHmacSignature(payload,apiUrl,HttpMethod.GET.toString());

       String encryptedRequest = encryptDecryptUtil.encryptionSsoRequest(payload,propertiesConfig.getSsoResponseEncryptionKey().getBytes());
        String userIpAddress = converter.getUserIpAddrress(httpServletRequest);

        HttpHeaders httpHeaders = hmacSignatureService.preparedHeader(statementAuth,accessToken);
        httpHeaders.add("user_ip", userIpAddress);

        HttpEntity<String> httpEntity = new HttpEntity<>(encryptedRequest, httpHeaders);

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

            String statementByDateApiUrl = String.format( StringConstants.STATEMENT_API_FORMAT, baseApiUrl, startDateTimeStamp, endDateTimeStamp, transactionHistoryRequest.getPageNumber(), transactionHistoryRequest.getPageSize());

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "statementByDateApiUrl :: {} } ", statementByDateApiUrl);

            return statementByDateApiUrl;
        }
        return baseApiUrl;
    }
}
