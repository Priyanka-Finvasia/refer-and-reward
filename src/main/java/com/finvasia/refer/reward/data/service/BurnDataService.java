package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.BalanceApiRequest;
import com.finvasia.refer.reward.data.dto.BalanceApiResponse;
import com.finvasia.refer.reward.data.dto.CheckBalanceDataResponse;
import com.finvasia.refer.reward.data.dto.ConfirmOrderRequest;
import com.finvasia.refer.reward.data.dto.ConfirmOrderResponse;
import com.finvasia.refer.reward.data.dto.CustomerBurnApiRequest;
import com.finvasia.refer.reward.data.dto.CustomerOrderRequest;
import com.finvasia.refer.reward.data.dto.InitiateOrderDataResponse;
import com.finvasia.refer.reward.data.dto.InitiateOrderRequest;
import com.finvasia.refer.reward.data.dto.InitiateOrderResponse;
import com.finvasia.refer.reward.data.dto.SsoTokenResponse;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import com.google.gson.Gson;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class BurnDataService {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final Converter converter;
    private final Gson gson;
    private final RestUtils restUtils;
    private final EncryptDecryptUtil encryptDecryptUtil;
    private final RandomNumberUtility randomNumberUtility;

    private final HmacSignatureService hmacSignatureService;

    private final UserProfile userProfile;

    public BurnDataService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
        Converter converter, Gson gson, RestUtils restUtils, EncryptDecryptUtil encryptDecryptUtil,
        RandomNumberUtility randomNumberUtility, HmacSignatureService hmacSignatureService,
        UserProfile userProfile) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.converter = converter;
        this.gson = gson;
        this.restUtils = restUtils;
        this.encryptDecryptUtil = encryptDecryptUtil;
        this.randomNumberUtility = randomNumberUtility;
        this.hmacSignatureService = hmacSignatureService;
        this.userProfile = userProfile;
    }


    public CheckBalanceDataResponse getBalanceCheck(
        CustomerBurnApiRequest customerBurnApiRequest) throws Exception {

        SsoTokenResponse ssoTokenResponse = getToken();

        String nonceBalance = UUID.randomUUID().toString();
        long timestampBalance = Instant.now().getEpochSecond(); // Unix time

        String mobileNumber = userProfile.getMobileNumber();
        String requestId  = randomNumberUtility.getRandomNumberGenerate();

        // Create the Balance api request
        BalanceApiRequest balanceRequest = createBalanceApiRequest(
            customerBurnApiRequest, requestId, mobileNumber);

        String json = gson.toJson(balanceRequest);
        String signAuthBalance = getSignAuth(nonceBalance, timestampBalance, json,
            propertiesConfig.getBalanceApiUrl());
        HttpHeaders apiHeaders = prepareHeader(signAuthBalance, ssoTokenResponse);
        String encryptedBody = encryptDecryptUtil.encrypt(json);
        HttpEntity<String> httpEntity = new HttpEntity<>(encryptedBody, apiHeaders);

        BalanceApiResponse balanceApiResponse = (BalanceApiResponse) callIntegrationApi(
            propertiesConfig.getBalanceApiUrl(),
            httpEntity,
            BalanceApiResponse.class
        );
        handleReferAndRewardResponse(balanceApiResponse, mobileNumber);
        return balanceApiResponse.getData();
    }

    public String initiateAndConfirmOrder(CustomerBurnApiRequest customerBurnApiRequest) throws Exception {

        SsoTokenResponse ssoTokenResponse = getToken();

        String nonceBalance = UUID.randomUUID().toString();
        long timestampBalance = Instant.now().getEpochSecond();

        String mobileNumber = userProfile.getMobileNumber();
        String requestId = randomNumberUtility.getRandomNumberGenerate();

        // Create the Balance api request
        InitiateOrderRequest initiateOrderRequest = createInitiateOrderRequest(
            customerBurnApiRequest, requestId, mobileNumber);

        String json = gson.toJson(initiateOrderRequest);
        String signAuthBalance = getSignAuth(nonceBalance, timestampBalance, json,
            propertiesConfig.getInitiateOrderApiUrl());
        HttpHeaders apiHeaders = prepareHeader(signAuthBalance, ssoTokenResponse);
        String encryptedBody = encryptDecryptUtil.encrypt(json);
        HttpEntity<String> httpEntity = new HttpEntity<>(encryptedBody, apiHeaders);
         InitiateOrderResponse initiateOrderResponse = (InitiateOrderResponse) callIntegrationApi(
            propertiesConfig.getInitiateOrderApiUrl(),
            httpEntity,
            InitiateOrderResponse.class
        );
        InitiateOrderDataResponse initiateOrderDataResponse = initiateOrderResponse.getData();
        String epayId = initiateOrderDataResponse.getEpayId();
        ConfirmOrderRequest confirmOrderRequest = ConfirmOrderRequest.builder().otp("012345").epayId(epayId).build();
        return confirmOrder(confirmOrderRequest, ssoTokenResponse);
        }

    public String confirmOrder(ConfirmOrderRequest confirmOrderRequest, SsoTokenResponse ssoTokenResponse) throws Exception {

        String nonceBalance = UUID.randomUUID().toString();
        long timestampBalance = Instant.now().getEpochSecond(); // Unix time

        String json = gson.toJson(confirmOrderRequest);
        String signAuthBalance = getSignAuth(nonceBalance, timestampBalance, json,
            propertiesConfig.getConfirmOrderApiUrl());
        HttpHeaders apiHeaders = prepareHeader(signAuthBalance, ssoTokenResponse);
        String encryptedBody = encryptDecryptUtil.encrypt(json);
        HttpEntity<String> httpEntity = new HttpEntity<>(encryptedBody, apiHeaders);

        ConfirmOrderResponse confirmOrderResponse = (ConfirmOrderResponse) callIntegrationApi(
            propertiesConfig.getConfirmOrderApiUrl(),
            httpEntity,
            ConfirmOrderResponse.class
        );

        return confirmOrderResponse.getData().getEpayTxnId();

    }


    public SsoTokenResponse getToken() {

        String nonce = UUID.randomUUID().toString();
        long unixTimestamp = Instant.now().getEpochSecond();
        String requestUri = propertiesConfig.getSsoAccessTokenApiUrl();

        String signAuth =generateHmacSignature(
            StringConstants.HTTP_METHOD, nonce, unixTimestamp, requestUri,
            StringConstants.PAYLOAD
        );

        return (SsoTokenResponse) callTokenIntegrationApi(
            nonce, unixTimestamp, requestUri, StringConstants.PAYLOAD, signAuth,
            SsoTokenResponse.class, null
        );
    }


    public Object callTokenIntegrationApi(String nonce, long unixTimestamp, String apiUrl,
        String requestBody, String signAuth, Class<?> responseClass,
        String ssoSignAuthToken) {

        HttpEntity<String> httpEntity = prepareHttpEntityForTokenAPI(requestBody, signAuth,
            ssoSignAuthToken);
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Calling integration API at: {}", apiUrl);

        ResponseEntity<String> responseEntity = restUtils.callRestApiGetResponseEntity(
            HttpMethod.POST, apiUrl, httpEntity.getHeaders(), httpEntity.getBody(),
            ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR
        );

        loggerUtils.printLogStatement(LogLevelEnum.INFO,
            "Complete response from integration API: {}", responseEntity);

        if (responseEntity.getStatusCode().is2xxSuccessful()) {
            String responseBody = responseEntity.getBody();

            if (responseBody == null) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "Empty response from vendor");
                throw new ValidationException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
            }

            String decryptedResponse = encryptDecryptUtil.decryptionSsoResponse(
                responseBody, propertiesConfig.getBurnApiEncryptionKey().getBytes());

            // Verify signature
            String createdSignAuth = generateHmacSignature(
                StringConstants.HTTP_SUCCESS, nonce, unixTimestamp, apiUrl, decryptedResponse
            );

            // Verify received signature
            List<String> receivedSignAuthHeader = responseEntity.getHeaders()
                .get(StringConstants.SIGN_AUTH);
            if (receivedSignAuthHeader != null && !receivedSignAuthHeader.isEmpty()) {
                String receivedSignAuth = receivedSignAuthHeader.get(0);

                if (createdSignAuth.equals(receivedSignAuth)) {
                    loggerUtils.printLogStatement(LogLevelEnum.INFO,
                        "Signature verified successfully");
                } else {
                    throw new ValidationException(
                        ReferAndRewardDataServiceErrorMessageCodeEnum.REFER_API_INVALID_RESPONSE);
                }
            }

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Decrypted Response Body: {}",
                decryptedResponse);

            return converter.convertJsonToObject(decryptedResponse, responseClass);
        } else {
            // Handle unsuccessful API call
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                "Error calling integration API at: {}. Status code: {}", apiUrl,
                responseEntity.getStatusCode());
            throw new ValidationException(
                ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
        }
    }

    private HttpEntity<String> prepareHttpEntityForTokenAPI(String requestBody, String signAuth,
        String ssoSignAuthToken) {

        HttpHeaders headers = new HttpHeaders();
        headers.set("client_id", propertiesConfig.getBurnApiClientId());
        headers.set("sign_auth", signAuth);
        headers.set("subClientId", propertiesConfig.getBurnApiSubClientId());

        if (ssoSignAuthToken != null) {
            headers.add("Authorization", "Bearer " + ssoSignAuthToken);
        }
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> httpEntity = new HttpEntity<>(requestBody, headers);

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "Prepared HttpEntity for API call: {}",
            httpEntity);

        return httpEntity;
    }

    private BalanceApiRequest createBalanceApiRequest(CustomerBurnApiRequest customerBurnApiRequest,
        String requestId, String mobileNumber) {
        return BalanceApiRequest.builder().requestId(requestId)
            .customerUniqueIdentifier(mobileNumber).programCode("shy")
            .customerIdentificationMethod("CUSTOMERID")
           .invoiceAmt(Double.parseDouble(customerBurnApiRequest.getAmount())).build();
    }

    private InitiateOrderRequest createInitiateOrderRequest(
        CustomerBurnApiRequest customerBurnApiRequest, String requestId,
        String mobileNumber) {
        return InitiateOrderRequest.builder().requestId(requestId)
            .customerUniqueIdentifier(mobileNumber).programCode("shy")
            .customerIdentificationMethod("CUSTOMERID")
            .orderNo(requestId)
            .invoiceAmt(Double.parseDouble(customerBurnApiRequest.getAmount())).build();
    }


    public Object callIntegrationApi(String apiUrl, HttpEntity httpEntity, Class<?> responseClass) {
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Calling integration API at: {}", apiUrl);

        ResponseEntity<String> responseEntity = null;
        try {
            responseEntity = restUtils.callRestApiGetResponseEntity(
                HttpMethod.POST, apiUrl, httpEntity.getHeaders(), httpEntity.getBody(),
                ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR
            );
        } catch (Exception e) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.ERROR,
                "ERROR: unable to call refer and reward due to {}", e);
            throw e;
        }

        logResponse(responseEntity);
        return handleResponse(responseEntity, responseClass);
    }

    private void logResponse(ResponseEntity<String> responseEntity) {
        if (responseEntity != null) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Complete response from integration API: {}", responseEntity);
        } else {
            loggerUtils.printLogStatement(LogLevelEnum.WARN,
                "Received null response from integration API.");
        }
    }

    private Object handleResponse(ResponseEntity<String> responseEntity, Class<?> responseClass) {
        if (responseEntity.getStatusCode().is2xxSuccessful()) {
            String responseBody = responseEntity.getBody();

            if (responseBody == null) {
                throw new ValidationException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
            }

            return handleDecryptedResponse(responseBody, responseClass);
        } else {

            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                "ERROR: calling integration API at: {}. Error details: {}", responseEntity);
            throw new ValidationException(
                ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
        }
    }

    private Object handleDecryptedResponse(String responseBody, Class<?> responseClass) {
        String decryptedResponse = decryptAndVerifyResponse(responseBody);
        if (decryptedResponse == null) {
            throw new ValidationException(
                ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
        }
        return convertResponse(decryptedResponse, responseClass);
    }

    private Object convertResponse(String responseBody, Class<?> responseClass) {
        return converter.convertJsonToObject(responseBody, responseClass);
    }

    private String decryptAndVerifyResponse(String bodyValue) {
        String decryptedResponse = encryptDecryptUtil.decrypt(bodyValue,
            propertiesConfig.getBurnApiEncryptionKey().getBytes());
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Decrypted Response: {}",
            decryptedResponse);
        return decryptedResponse;
    }

    private void handleReferAndRewardResponse(
        BalanceApiResponse balanceApiResponse, String mobileNumber) {

        if (balanceApiResponse != null) {
            String responseCode = String.valueOf(balanceApiResponse.getCode());

            if (StringConstants.HTTP_SUCCESS.equals(responseCode)) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO,
                    "SUCCESS response received for mobileNumber={}, success Response={}",
                    mobileNumber,
                    balanceApiResponse);
            } else {
                String failureReason = balanceApiResponse.getData() != null
                    ? (String) balanceApiResponse.getFailureReasons()
                    : "Unknown reason";

                loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                    "Failed to process event: mobileNumber={}, failureReason={}", mobileNumber,
                    failureReason);
            }
        }
    }

    private HttpHeaders prepareHeader(String signAuth, SsoTokenResponse ssoTokenResponse) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("client_id", propertiesConfig.getBurnApiClientId());
        headers.set("sign_auth", signAuth);
        headers.set("subClientId", propertiesConfig.getBurnApiSubClientId());
        headers.setBearerAuth(ssoTokenResponse.getData().getAccessToken());
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private String getSignAuth(String nonce, long timestamp, String body, String requestUri)
        throws Exception {
        // Generate HMAC signature
        return generateHmacSignature(propertiesConfig.getBurnApiClientId(),
            propertiesConfig.getBurnApiClientSecret(),
            propertiesConfig.getBurnApiClientKey(), StringConstants.HTTP_METHOD,
            nonce, timestamp, requestUri, body);
    }

    public String generateHmacSignature(String clientId, String clientSecret, String clientKey,
        String httpMethod,
        String nonce, long timestamp, String requestUri, String payload) throws Exception {

        String hashBody = payload.isEmpty() ? "" : hashPayload(payload);
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "HashBody: {}", hashBody);

        String encodedUri = URLEncoder.encode(requestUri, StandardCharsets.UTF_8.toString())
            .toLowerCase();
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Encoded Request URI: {}", encodedUri);

        String rawHmacString = String.join("|", clientId, httpMethod, encodedUri, nonce,
            String.valueOf(timestamp), hashBody);
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "HMAC Raw String: {}", rawHmacString);

        // Hash raw HMAC string using HMAC-SHA256 and encode using Base64
        String signature = hmacSha256(rawHmacString, clientSecret);
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Signature: {}", signature);

        // Prepare the sign_auth value
        String signAuth = String.join(":", clientKey, signature, nonce, String.valueOf(timestamp));
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Sign Auth: {}", signAuth);

        return signAuth;
    }

    private String hmacSha256(String data, String key) throws Exception {
        Mac sha256Hmac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8),
            "HmacSHA256");
        sha256Hmac.init(secretKey);
        byte[] hash = sha256Hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(hash);
    }

    private String hashPayload(String payload) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(hash);
    }

    public String generateHmacSignature(String httpMethod, String nonce, long timestamp,
        String requestUri, String payload) {
        try {
            String signature = hmacSignatureService.createSignature(payload, requestUri,
                propertiesConfig.getBurnApiClientId(), httpMethod, nonce,
                timestamp, propertiesConfig.getBurnApiClientSecret());
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "signature:: {}", signature);
            String signAuth = String.join(":", propertiesConfig.getBurnApiClientKey(), signature,
                nonce,
                String.valueOf(timestamp));
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Sign Auth:: {}", signAuth);

            return signAuth;
        } catch (Exception e) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                "ERROR: unable to generate Hmac Signature due to {}", e);
            return null;
        }
    }
}

