package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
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
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class RewardTransactionHistoryService {

    private final EncryptDecryptUtil encryptDecryptUtil;
    private final Converter converter;
    private final PropertiesConfig propertiesConfig;
    private final LoggerUtils loggerUtils;
    private final RestUtils restUtils;
    private final UserProfile userProfile;
    private final HmacSignatureService hmacSignatureService;

    public RewardTransactionHistoryService(EncryptDecryptUtil encryptDecryptUtil, Converter converter,
                                           PropertiesConfig propertiesConfig, LoggerUtils loggerUtils, RestUtils restUtils,
                                           UserProfile userProfile,
                                           HmacSignatureService hmacSignatureService) {
        this.encryptDecryptUtil = encryptDecryptUtil;
        this.converter = converter;
        this.propertiesConfig = propertiesConfig;
        this.loggerUtils = loggerUtils;
        this.restUtils = restUtils;
        this.userProfile = userProfile;
        this.hmacSignatureService = hmacSignatureService;
    }

    public RewardTransactionHistory getRewardTransactionHistory(TransactionHistoryRequest transactionHistoryRequest, HttpServletRequest httpServletRequest) {

        validateTransactionHistoryRequestData(transactionHistoryRequest);

        String nonce = UUID.randomUUID().toString();
        long timestamp = Instant.now().getEpochSecond();
        String clientId = propertiesConfig.getSsoTokenClientId();
        String clientSecret = propertiesConfig.getSsoTokenClientSecret();
        String clientKey = propertiesConfig.getSsoTokenClientKey();
        String ssoResponseEncryptionKey = propertiesConfig.getSsoResponseEncryptionKey();

        String signAuth = hmacSignatureService.generateHmacSignature(
                HttpMethod.POST.toString(), nonce, timestamp, propertiesConfig.getSsoAccessTokenApiUrl(), StringConstants.PAYLOAD, clientId, clientSecret, clientKey
        );

        String accessToken = hmacSignatureService.getAccessToken(signAuth);

        String apiUrl = getStatementApiUrl(transactionHistoryRequest);

        String statementAuth = hmacSignatureService.generateHmacSignature(
                HttpMethod.GET.toString(), nonce, timestamp, apiUrl, StringConstants.PAYLOAD, clientId, clientSecret, clientKey
        );

        String encryptedPayload = encryptDecryptUtil.encryptAESGCM(StringConstants.PAYLOAD, ssoResponseEncryptionKey.getBytes());

        String userIpAddress = converter.getUserIpAddress(httpServletRequest);

        HttpHeaders httpHeaders = hmacSignatureService.preparedHeader(statementAuth, accessToken);

        httpHeaders.add("user_ip", userIpAddress);

        HttpEntity<String> httpEntity = new HttpEntity<>(encryptedPayload, httpHeaders);

        String statementResponse = restUtils.callRestApi(HttpMethod.GET, apiUrl, httpEntity.getHeaders(), httpEntity, ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR);

        String decryptionSsoResponse = encryptDecryptUtil.decryptAESGCM(statementResponse, ssoResponseEncryptionKey.getBytes());
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Decrypted statement response: {}", decryptionSsoResponse);

        TransactionHistoryResponse transactionHistoryResponse = converter.convertGsonToObject(decryptionSsoResponse, TransactionHistoryResponse.class);
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Parsed TransactionHistoryResponse: {}", transactionHistoryResponse);

        RewardTransactionHistory rewardTransactionHistory = new RewardTransactionHistory();

        rewardTransactionHistory.setCashBackList(Collections.emptyList());

        if (transactionHistoryResponse != null && transactionHistoryResponse.isSuccess()) {
            List<StatementResponse> boostList = Optional.ofNullable(transactionHistoryResponse.getStatementResponses())
                    .orElse(Collections.emptyList())
                    .stream()
                    .peek(statement -> {
                        statement.setTransactionDate(DateTimeUtils.convertTimeStampToLocalDateTime(statement.getTimestamp()));
                        statement.setTimestamp(null);
                    })
                    .toList();

            rewardTransactionHistory.setBoostList(boostList);
        } else {
            rewardTransactionHistory.setBoostList(Collections.emptyList());
        }

        return rewardTransactionHistory;
    }

    public void validateTransactionHistoryRequestData(TransactionHistoryRequest request) {
        if (Objects.isNull(request)) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Empty Transaction History Request");
            return;
        }

        validateDateField(request.getStartDate(), "Start Date");
        validateDateField(request.getEndDate(), "End Date");
        validateNumericField(request.getPageSize(), "Page Size");
        validateNumericField(request.getPageNumber(), "Page Number");
    }

    private void validateDateField(String date, String label) {
        if (StringUtils.hasText(date)) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "{} :: {}", label, date);
            DateTimeUtils.isDateValid(date);
        }
    }

    private void validateNumericField(String value, String label) {
        if (StringUtils.hasText(value)) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "{} :: {}", label, value);
            if (!value.matches(Constants.RegexpPattern.PAGE_PATTERN)) {
                throw new ValidationException("Invalid " + label.toLowerCase() + ": should be numeric");
            }
        }
    }

    String getStatementApiUrl(TransactionHistoryRequest request) {
        String mobileNumber = userProfile.getMobileNumber();
        String baseApiUrl = propertiesConfig.getStatementApiUrl()
                .replace(StringConstants.USER_ID, mobileNumber);

        if (StringUtils.hasText(request.getStartDate()) && StringUtils.hasText(request.getEndDate())) {
            String startTimestamp = DateTimeUtils.convertStringDateToTimeStamp(request.getStartDate());
            String endTimestamp = DateTimeUtils.convertStringDateToTimeStamp(request.getEndDate());

            loggerUtils.printLogStatement(
                    LogLevelEnum.INFO,
                    "Converted startTimestamp: {}, endTimestamp: {}",
                    startTimestamp, endTimestamp
            );

            String formattedUrl = String.format(
                    StringConstants.STATEMENT_API_FORMAT,
                    baseApiUrl, startTimestamp, endTimestamp, request.getPageNumber(), request.getPageSize()
            );

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Generated statement URL: {}", formattedUrl);

            return formattedUrl;
        }

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Returning base statement URL: {}", baseApiUrl);
        return baseApiUrl;
    }

}
