package com.finvasia.refer.reward.data.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.PointStatementResponse;
import com.finvasia.refer.reward.data.dto.StatementData;
import com.finvasia.refer.reward.data.dto.StatementResponse;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PointStatementService {

    private final LoggerUtils loggerUtils;
    private final RestUtils restUtils;
    private final PropertiesConfig propertiesConfig;
    private final Converter converter;
    private final AuthenticationService authenticationService;
    private final EncryptDecryptUtil encryptDecryptUtil;
    private final UserProfile userProfile;
    private final HmacSignatureService hmacSignatureService;

    public PointStatementService(LoggerUtils loggerUtils,
            RestUtils restUtils,
            PropertiesConfig propertiesConfig,
            Converter converter,
            AuthenticationService authenticationService, EncryptDecryptUtil encryptDecryptUtil,UserProfile userProfile,
            HmacSignatureService hmacSignatureService) {
        this.loggerUtils = loggerUtils;
        this.restUtils = restUtils;
        this.propertiesConfig = propertiesConfig;
        this.converter = converter;
        this.authenticationService = authenticationService;
        this.encryptDecryptUtil = encryptDecryptUtil;
        this.userProfile =userProfile;
        this.hmacSignatureService = hmacSignatureService;
    }

    public StatementResponse getStatementByDate(HttpServletRequest request) {
        try {
            String ipAddress = authenticationService.getRemoteAddr(request);
            String userId = userProfile.getMobileNumber();
            long end = Instant.now().toEpochMilli();
            long start = Instant.now().minus(360, ChronoUnit.DAYS).toEpochMilli();

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "\nuserId={}, start={}, end={}, ip={}\n",
                    userId, start, end, ipAddress);

            String clientId = propertiesConfig.getSsoTokenClientId();
            String clientSecret = propertiesConfig.getSsoTokenClientSecret();
            String clientKey = propertiesConfig.getSsoTokenClientKey();
            String nonce = UUID.randomUUID().toString();
            long timestamp = Instant.now().getEpochSecond();

            String accessToken = generateAccessToken(clientId, clientSecret, clientKey, nonce,timestamp);

            String pointStatementUrl = propertiesConfig
                    .getPointStatementByDateUrl()
                    .replace("[MOBILE]", userId)
                    .replace("[START-DATE]", String.valueOf(start))
                    .replace("[END-DATE]", String.valueOf(end));

            String signAuth = hmacSignatureService.generateHmacSignature("GET", nonce, timestamp, pointStatementUrl, Constants.StringConstants.PAYLOAD, clientId, clientSecret, clientKey
            );

            loggerUtils.printLogStatement(LogLevelEnum.DEBUG, " Generated signAuth: {}", signAuth);

            PointStatementResponse response = (PointStatementResponse)
                    callGetApi(pointStatementUrl, signAuth, accessToken, "127.0.0.1", PointStatementResponse.class);

            if (response == null || !Boolean.TRUE.equals(response.getSuccess()) || response.getCode() != 200) {
                loggerUtils.printLogStatement(LogLevelEnum.ERROR, "Invalid response received: {}", response);
                throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
            }

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "SUCCESS getStatementByDate | transactions={}", response.getData().size());

            List<StatementData> data = response.getData().stream()
                    .map(pointTransaction -> StatementData.builder()
                            .timestamp(pointTransaction.getTimestamp())
                            .description(pointTransaction.getDescription())
                            .type(pointTransaction.getType())
                            .points(pointTransaction.getPoints() != null ? pointTransaction.getPoints().intValue() : 0)
                            .orderId(pointTransaction.getOrderId())
                            .transactionDate(converter.currentDate())
                            .build()
                    )
                    .collect(Collectors.toList());

            return StatementResponse.builder()
                    .boastList(data)
                    .failureReasons(Collections.emptyList())
                    .build();

        } catch (Exception e) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.ERROR, "Error in getStatementByDate {}", e);
            throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
        }
    }

    private String generateAccessToken(String clientId,String clientSecret,String clientKey, String nonce, long timestamp) {

        try {

            String url = propertiesConfig.getSsoAccessTokenApiUrl();
            loggerUtils.printLogStatement(LogLevelEnum.INFO, " Generating Access Token | url={}", url);

            String signAuth = hmacSignatureService.generateHmacSignature("POST", nonce, timestamp, url, Constants.StringConstants.PAYLOAD, clientId, clientSecret, clientKey
            );

            HttpHeaders headers = new HttpHeaders();
            headers.set(Constants.StringConstants.CLIENT_ID, propertiesConfig.getSsoTokenClientId());
            headers.set(Constants.StringConstants.SIGN_AUTH, signAuth);

            ResponseEntity<String> response = restUtils.callRestApiGetResponseEntity(
                    HttpMethod.POST, url, headers, Constants.StringConstants.PAYLOAD,
                    ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR);

            loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "Raw Token API Response: {}", response.getBody());

            String decrypted = encryptDecryptUtil.decryptAESGCM(response.getBody(),
                    propertiesConfig.getSsoTokenEncryptionKey().getBytes());
            loggerUtils.printLogStatement(LogLevelEnum.INFO,
                    "Decrypted Token Response: {}", decrypted);

            JsonNode node = new ObjectMapper().readTree(decrypted);

            return node.path("Data").path("access_token").asText();

        } catch (Exception e) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.ERROR, "Error generating token {}", e);
            throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
        }
    }

    private Object callGetApi(String url, String signAuth, String token, String ip,
            Class<?> responseClass) {

        try {
            HttpHeaders headers = getHttpHeaders(signAuth, token, ip);
            loggerUtils.printLogStatement(LogLevelEnum.INFO, " Calling GET API | url={}, headers={}", url, headers);

            ResponseEntity<String> response = restUtils.callRestApiGetResponseEntity(
                    HttpMethod.GET, url, headers, null,
                    ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR
            );

            loggerUtils.printLogStatement(LogLevelEnum.DEBUG, " Raw API Response: {}", response.getBody());

            String decrypted = encryptDecryptUtil.decryptAESGCM(
                    response.getBody(), propertiesConfig.getSsoTokenEncryptionKey().getBytes());

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Decrypted Response {}", decrypted);

            return converter.convertJsonToObject(decrypted, responseClass);

        } catch (Exception e) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.ERROR, "Error in GET API {}", e);
            throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
        }
    }

    private HttpHeaders getHttpHeaders(String signAuth, String token, String ipAddress) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(Constants.StringConstants.SIGN_AUTH, signAuth);
        headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        headers.set(Constants.StringConstants.CLIENT_ID, propertiesConfig.getSsoTokenClientId());
        headers.set(Constants.StringConstants.CUSTOMER_IP, ipAddress);
        headers.set(Constants.StringConstants.SUB_CLIENT_ID,"47700000000002");
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}