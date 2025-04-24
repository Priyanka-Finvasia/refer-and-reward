package com.finvasia.refer.reward.data.service;

import static com.finvasia.refer.reward.data.constants.Constants.RegexpPattern.ID_PATTERN;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ExpectationFailedException;
import com.finvasia.common.exceptions.GenericException;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;

import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.config.StaticConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.AuthTokenRequest;
import com.finvasia.refer.reward.data.dto.AuthTokenResponse;
import com.finvasia.refer.reward.data.dto.CommonReferAndRewardResponse;
import com.finvasia.refer.reward.data.dto.CustomerEventRequest;
import com.finvasia.refer.reward.data.dto.CustomerProfileRequest;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.dto.CustomerTransactionRequest;
import com.finvasia.refer.reward.data.dto.TransactionRequest;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.enums.WebEngageEventType;
import com.finvasia.refer.reward.data.model.EventRequest;
import com.finvasia.refer.reward.data.model.Payload;
import com.finvasia.refer.reward.data.model.Reward;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import com.finvasia.refer.reward.data.util.WebEngageEventUtils;
import com.google.gson.Gson;
import jakarta.transaction.Transactional;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

@Service
public class ReferAndRewardDataService {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final Converter converter;
    private final Gson gson;
    private final RestUtils restUtils;
    private final EncryptDecryptUtil encryptDecryptUtil;
    private final ReferAndRewardRepository referAndRewardRepository;
    private final RandomNumberUtility randomNumberUtility;

    private final StaticConfig staticConfig;
    private final DateTimeUtils dateTimeUtils;
    private final WebEngageEventUtils webEngageEventUtils;

    public ReferAndRewardDataService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
                                     Converter converter, Gson gson, RestUtils restUtils, EncryptDecryptUtil encryptDecryptUtil,
                                     ReferAndRewardRepository referAndRewardRepository,
                                     RandomNumberUtility randomNumberUtility, StaticConfig staticConfig,
        DateTimeUtils dateTimeUtils,
        WebEngageEventUtils webEngageEventUtils) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.converter = converter;
        this.gson = gson;
        this.restUtils = restUtils;
        this.encryptDecryptUtil = encryptDecryptUtil;
        this.referAndRewardRepository = referAndRewardRepository;
        this.randomNumberUtility = randomNumberUtility;
        this.staticConfig = staticConfig;
        this.dateTimeUtils = dateTimeUtils;
        this.webEngageEventUtils = webEngageEventUtils;
    }

    @Retryable(retryFor = {HttpClientErrorException.class,
            HttpServerErrorException.class}, maxAttempts = 3, backoff = @Backoff(delay = 500))
    public void processCustomerRequest(CustomerReferAndRewardRequest customerReferAndRewardRequest) {
        String eventType = customerReferAndRewardRequest.getEventType();
        String mobileNumber = customerReferAndRewardRequest.getMobileNumber();
        String requestId;
        boolean noNeedToSave = false;
        if (customerReferAndRewardRequest.getRequestId() == null) {
            // Check if the customer has already been processed
            checkIfAlreadyProcessed(eventType, mobileNumber);
            requestId = randomNumberUtility.getRandomNumberGenerate();
        } else {
            // BG Cron data
            requestId = customerReferAndRewardRequest.getRequestId();
            noNeedToSave = true;
        }

        // Create the customer profile request
        CustomerProfileRequest customerProfileRequest = createCustomerProfileRequest(customerReferAndRewardRequest, requestId, mobileNumber);

        // Make the API call and handle response (either success or failure)
        CommonReferAndRewardResponse commonReferAndRewardResponse = makeApiCall(customerProfileRequest, mobileNumber,propertiesConfig.getReferAndRewardProcessCustomerApiUrl());

        // Handle the response after API call (success or failure)
        handleReferAndRewardResponse(commonReferAndRewardResponse, mobileNumber,customerReferAndRewardRequest, requestId, StringConstants.CUSTOMER_REGISTER,
                commonReferAndRewardResponse == null, noNeedToSave);
    }

    private void checkIfAlreadyProcessed(String eventType, String mobileNumber) {
        List<ReferAndReward> records = referAndRewardRepository
                .findByEventTypeAndMobileNumber(eventType, mobileNumber)
                .orElse(Collections.emptyList());

        if (!records.isEmpty() && !records.get(0).isEligibleForReferAndReward()) {
            throw new ExpectationFailedException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.ALREADY_PROCESSED_CUSTOMER);
        }
    }


    private CustomerProfileRequest createCustomerProfileRequest(
            CustomerReferAndRewardRequest customerReferAndRewardRequest, String requestId,
            String mobileNumber) {
        CustomerProfileRequest customerProfileRequest = new CustomerProfileRequest();
        customerProfileRequest.setRequestId(requestId);
        customerProfileRequest.setUniqueCustomerId(mobileNumber);
        customerProfileRequest.setRegistrationDate(converter.currentDate());
        customerProfileRequest.setCustomerName(customerReferAndRewardRequest.getCustomerName());
        customerProfileRequest.setMobileNumber(mobileNumber);
        return customerProfileRequest;
    }

    public CommonReferAndRewardResponse makeApiCall(Object request, String mobileNumber,
                                                     String apiUrl) {
        try {
            if (staticConfig.isDownTimeEnableForReferAndRewardFlag()) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO,
                        "Down Time flag is on so we are not calling refer and reward api due flag"
                                + staticConfig.isDownTimeEnableForReferAndRewardFlag());
                return null;
            }
            return (CommonReferAndRewardResponse) callIntegrationApi(
                    apiUrl,
                    request,
                    CommonReferAndRewardResponse.class,
                    true,
                    true
            );
        } catch (Exception e) {
            // Log error and handle API failure scenario
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                    "API call failed for customer: {}, Error: {}", mobileNumber, e.getMessage());
            return null;
        }
    }


    @Retryable(retryFor = {HttpClientErrorException.class,
            HttpServerErrorException.class}, maxAttempts = 3, backoff = @Backoff(delay = 500))
    public void processTransactionRequest(CustomerTransactionRequest customerTransactionRequest) {
        String mobileNumber = customerTransactionRequest.getMobileNumber();
        String requestId = null;

        boolean noNeedToSave = false;
        if (customerTransactionRequest.getRequestId() == null) {
            requestId = randomNumberUtility.getRandomNumberGenerate();
        } else {
            // BG Cron data
            requestId = customerTransactionRequest.getRequestId();
            noNeedToSave = true;
        }

        // Create the transaction request
        TransactionRequest transactionRequest = createTransactionRequest(customerTransactionRequest,
                requestId);

        // Make the API call and handle response (either success or failure)
        CommonReferAndRewardResponse commonReferAndRewardResponse = makeApiCall(transactionRequest,
                mobileNumber, propertiesConfig.getReferAndRewardProcessTransactionApiUrl());

        // Handle the response after API call (success or failure)
        handleReferAndRewardResponse(commonReferAndRewardResponse, mobileNumber,
                customerTransactionRequest, requestId,
                StringConstants.TRANSACTION_PROCESS, commonReferAndRewardResponse == null,
                noNeedToSave);
    }

    private TransactionRequest createTransactionRequest(
            CustomerTransactionRequest customerTransactionRequest, String requestId) {
        TransactionRequest transactionRequest = new TransactionRequest();
        transactionRequest.setRequestId(requestId);
        transactionRequest.setUniqueCustomerId(customerTransactionRequest.getMobileNumber());
        transactionRequest.setTransactionAmount(customerTransactionRequest.getTransactionAmount());
        transactionRequest.setTransactionDate(converter.currentDate());
        transactionRequest.setTransactionType(customerTransactionRequest.getTransactionType());
        transactionRequest.setTransactionId(customerTransactionRequest.getTransactionId());
        transactionRequest.setProduct(customerTransactionRequest.getTransactionSubType());
        return transactionRequest;
    }

    @Retryable(retryFor = {HttpClientErrorException.class,
            HttpServerErrorException.class}, maxAttempts = 3, backoff = @Backoff(delay = 500))
    public void processEventRequest(CustomerEventRequest customerEventRequest) {
        // Extracting request details
        String eventType = customerEventRequest.getEventType();
        String mobileNumber = customerEventRequest.getMobileNumber();
        String fipId = customerEventRequest.getFipId();
        String accountNumber = customerEventRequest.getAccountNumber();

        String requestId = null;
        boolean noNeedToSave = false;
        if (customerEventRequest.getRequestId() == null) {
            // Check if the event has already been processed
            if (isEventAlreadyProcessed(eventType, mobileNumber, fipId, accountNumber)) {
                loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                        "Event already processed for fipId={}, accountNumber={}", fipId, accountNumber);
                throw new GenericException(
                        ReferAndRewardDataServiceErrorMessageCodeEnum.ALREADY_PROCESSED_EVENT);
            }
            requestId = randomNumberUtility.getRandomNumberGenerate();
        } else {
            // BG Cron data
            requestId = customerEventRequest.getRequestId();
            noNeedToSave = true;
        }

        // Logging the received request details
        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Processing event request: eventType={}, mobileNumber={}, fipId={}, accountNumber={}, requestId={}",
                eventType, mobileNumber, fipId, accountNumber, requestId);

        // Handle eligible events
        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Customer is eligible for Refer and Reward: mobileNumber={}, eventType={}",
                mobileNumber, eventType);

        // Create EventRequest and make API call
        EventRequest eventRequest = createEventRequest(customerEventRequest, requestId,
                mobileNumber);
        CommonReferAndRewardResponse commonReferAndRewardResponse = makeApiCall(eventRequest,
                mobileNumber, propertiesConfig.getReferAndRewardProcessEventApiUrl());

        // Handle the API response (success or failure)
        handleReferAndRewardResponse(commonReferAndRewardResponse, mobileNumber,
                customerEventRequest, requestId, StringConstants.EVENT_PROCESS,
                commonReferAndRewardResponse == null, noNeedToSave);
    }

    // Helper method to check if the event has already been processed
    private boolean isEventAlreadyProcessed(String eventType, String mobileNumber, String fipId,
                                            String accountNumber) {
        List<ReferAndReward> referAndRewards = referAndRewardRepository.findByEventTypeAndMobileNumber(
                        eventType, mobileNumber)
                .orElse(Collections.emptyList());

        return referAndRewards.stream().anyMatch(referAndReward ->
                referAndReward.getFipId().equals(fipId) && referAndReward.getAccountNumber()
                        .equals(accountNumber) && !referAndReward.isEligibleForReferAndReward()
        );
    }

    // Helper method to create the EventRequest
    private EventRequest createEventRequest(CustomerEventRequest customerEventRequest,
                                            String requestId, String mobileNumber) {
        return new EventRequest(
                requestId,
                mobileNumber,
                converter.currentDate(),
                customerEventRequest.getActivityId(),
                customerEventRequest.getEventType(),
                "SA"
        );
    }

    private void handleReferAndRewardResponse(
            CommonReferAndRewardResponse commonReferAndRewardResponse, String mobileNumber,
            Object request, String requestId,
            String eventProcess, boolean handleExceptionCase, boolean noNeedToSave) {

        if (commonReferAndRewardResponse != null) {
            String responseCode = String.valueOf(commonReferAndRewardResponse.getResponseCode());

            if (StringConstants.HTTP_SUCCESS.equals(responseCode)) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO,
                        "SUCCESS response received for mobileNumber={}, success Response={}", mobileNumber, commonReferAndRewardResponse);
            } else {
                String failureReason = commonReferAndRewardResponse.getPayload() != null
                        ? commonReferAndRewardResponse.getPayload().getFailureReason()
                        : "Unknown reason";

                loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                        "Failed to process event: mobileNumber={}, failureReason={}", mobileNumber,
                        failureReason);
            }
        }

        saveReferAndReward(commonReferAndRewardResponse, mobileNumber, eventProcess, requestId,
                handleExceptionCase, request, noNeedToSave);
    }


    private ReferAndReward saveReferAndReward(
            CommonReferAndRewardResponse commonReferAndRewardResponse, String mobileNumber,
            String requestType, String requestId, boolean handleExceptionCase, Object request,
            boolean noNeedToSave) {
        ReferAndReward referAndReward;
        if (noNeedToSave) {
            referAndReward = referAndRewardRepository.findByRequestIdAndMobileNumber(requestId, mobileNumber).orElseGet(ReferAndReward::new);
        } else {
            referAndReward = new ReferAndReward();
        }

        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Saving Refer and Reward: mobileNumber={}, eventType={}, requestType={}, fipId={}, accountNumber={}, requestId={}",
                mobileNumber, requestType, requestType, null, null, requestId);

        // Initialize common fields
        referAndReward.setMobileNumber(mobileNumber);
        referAndReward.setRequestId(requestId);
        referAndReward.setRequestType(requestType);

        // Determine request type and set fields accordingly
        if (request instanceof CustomerReferAndRewardRequest customerRequest) {
            referAndReward.setCustomerName(customerRequest.getCustomerName());
            referAndReward.setEventType(customerRequest.getEventType());

        } else if (request instanceof CustomerTransactionRequest transactionRequest) {
            referAndReward.setTransactionAmount(
                    String.valueOf(transactionRequest.getTransactionAmount()));
            referAndReward.setTransactionType(transactionRequest.getTransactionType());
            referAndReward.setTransactionSubType(transactionRequest.getTransactionSubType());
            referAndReward.setTransactionId(transactionRequest.getTransactionId());
            referAndReward.setEventType(transactionRequest.getEventType());

        } else if (request instanceof CustomerEventRequest eventRequest) {
            referAndReward.setActivityId(eventRequest.getActivityId());
            referAndReward.setEventType(eventRequest.getEventType());
            referAndReward.setFipId(eventRequest.getFipId());
            referAndReward.setAccountNumber(eventRequest.getAccountNumber());
        } else {
            loggerUtils.printLogStatement(LogLevelEnum.WARN, "Unknown request type received: {}",
                    request.getClass().getName());
        }

        // Set fields from the response, if provided
        if (commonReferAndRewardResponse != null) {
            Payload payload = commonReferAndRewardResponse.getPayload();

            if (payload != null && payload.getRewards() != null && !payload.getRewards()
                    .isEmpty()) {
                Reward reward = payload.getRewards().get(0);

                referAndReward.setDenomination(reward.getDenomination());
                referAndReward.setAccrualDate(converter.convertRewardReferDate(reward.getAccrualDate()));
                referAndReward.setExpiryDate(converter.convertRewardReferDate(reward.getExpiryDate()));
                referAndReward.setPointStatus(reward.getPointStatus());
                referAndReward.setOfferId(reward.getOfferId());
                referAndReward.setRewardType(reward.getKind());
                referAndReward.setCurrency(reward.getCurrency());
                referAndReward.setCurrencyValue(reward.getCurrencyValue());
            }
            referAndReward.setEligibleForRetry(false);
        } else {
            // Set retry eligibility based on handleExceptionCase flag
            referAndReward.setEligibleForRetry(handleExceptionCase);
        }
        // Save the entity
        referAndRewardRepository.save(referAndReward);
        sendWebEngageEvent(referAndReward);
        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Refer and Reward record saved successfully for mobileNumber={}, requestId={}",
                mobileNumber, requestId);

        return referAndReward;
    }

    private void sendWebEngageEvent(ReferAndReward referAndReward) {

        String mobileNumber = referAndReward.getMobileNumber();

        WebEngageEventType webEngageEventType = WebEngageEventType.fromString(referAndReward.getEventType());

        if(Objects.isNull(webEngageEventType)){
            loggerUtils.printLogStatement(LogLevelEnum.INFO,"No webEngageEventType found ");
            return;
        }
        loggerUtils.printLogStatement(LogLevelEnum.INFO,"sending webEngageEvent :: {} ",webEngageEventType);
        switch (webEngageEventType){
            case ONBOARDING -> webEngageEventUtils.sendOnboardingEvent(mobileNumber);
            case SA_AGGREGATOR -> webEngageEventUtils.checkAndSendAggregatorEvent(mobileNumber);
            case FULL_KYC_COMPLETION ->webEngageEventUtils.sendLkycCompletionEvent(mobileNumber);
        }
    }

    private String decryptAndVerifyResponse(String bodyValue) {
        String decryptedResponse = encryptDecryptUtil.decryption(bodyValue,
                propertiesConfig.getEncryptionDecryptionSecretKeyIv(),
                propertiesConfig.getEncryptionDecryptionSecretKey());
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Decrypted Response: {}",
                decryptedResponse);
        return decryptedResponse;
    }

    public AuthTokenResponse getAuthTokenForReferAndReward() {
        AuthTokenRequest authTokenRequest = AuthTokenRequest.builder()
                .clientId(propertiesConfig.getClientId())
                .clientSecret(propertiesConfig.getClientSecret())
                .grantType(propertiesConfig.getGrantType()).scope(propertiesConfig.getScope()).build();
        return (AuthTokenResponse) callIntegrationApi(
                propertiesConfig.getReferAndRewardAuthTokenApiUrl(), authTokenRequest,
                AuthTokenResponse.class, false, false);
    }


    /**
     * Calls the integration API with the specified URL, request body, and handles authentication
     * headers.
     *
     * @param apiUrl              The URL of the integration API.
     * @param requestBody         The request body to send.
     * @param responseClass       The expected response class type.
     * @param authTokenHeaderSkip Flag indicating whether to skip authentication header.
     * @param encryptedBody       Flag indicating whether the request body is encrypted.
     * @return The deserialized response object.
     * @throws ValidationException If there is an error or no data found in the response.
     */
    public Object callIntegrationApi(String apiUrl, Object requestBody, Class<?> responseClass,
                                     boolean authTokenHeaderSkip, boolean encryptedBody) {
        // Log API call initiation
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Calling integration API at: {}", apiUrl);

        // Prepare HTTP entity with appropriate headers and body
        HttpEntity<String> httpEntity = prepareHttpEntityForAPI(requestBody, authTokenHeaderSkip,
                encryptedBody);

        // Make the API call and retrieve the response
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

        // Log complete response from the integration API
        logResponse(responseEntity);

        // Handle the response based on status
        return handleResponse(responseEntity, authTokenHeaderSkip, responseClass);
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

    private Object handleResponse(ResponseEntity<String> responseEntity,
                                  boolean authTokenHeaderSkip, Class<?> responseClass) {
        if (responseEntity.getStatusCode().is2xxSuccessful()) {
            String responseBody = responseEntity.getBody();

            if (responseBody == null) {
                throw new ValidationException(
                        ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
            }

            // Decrypt if necessary and convert the response
            return authTokenHeaderSkip ? handleDecryptedResponse(responseBody, responseClass)
                    : convertResponse(responseBody, responseClass);
        } else {
            // Handle unsuccessful response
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


    private HttpEntity<String> prepareHttpEntityForAPI(Object requestBody,
                                                       boolean authTokenHeaderSkip, boolean encryptedBody) {
        // Convert the request body object to a plain string
        String finalRequestBody = gson.toJson(requestBody);
        // Create HttpHeaders for the API request
        HttpHeaders apiHeaders = new HttpHeaders();
        if (authTokenHeaderSkip) {
            AuthTokenResponse authTokenResponse = getAuthTokenForReferAndReward();
            apiHeaders.setBearerAuth(authTokenResponse.getAccessToken());
            apiHeaders.setContentType(MediaType.TEXT_PLAIN);
            apiHeaders.set("clientId", propertiesConfig.getClientId());
        } else {
            apiHeaders.setContentType(MediaType.APPLICATION_JSON);
        }

        if (encryptedBody) {
            String body = encryptDecryptUtil.encryption(
                    converter.convertJsonToObject(Collections.singletonMap("apiBody", requestBody)),
                    propertiesConfig.getEncryptionDecryptionSecretKeyIv(),
                    propertiesConfig.getEncryptionDecryptionSecretKey());
            return new HttpEntity<>(body, apiHeaders);
        }

        // Log the request details
        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Request body: {}, Headers: {}, Complete request: {}", finalRequestBody, apiHeaders,
                requestBody);

        return new HttpEntity<>(finalRequestBody, apiHeaders);
    }

    @Transactional
    public int unlockRewards(String referRewardsId) {

        ValidateRreferRewardsId(referRewardsId);
        ReferAndReward referAndRewards = referAndRewardRepository.findById(
            Long.valueOf(referRewardsId)).orElseThrow(() -> new ValidationException(
            ReferAndRewardDataServiceErrorMessageCodeEnum.NO_REWARD_FOUND));

        Date rewardExpiredDate = Objects.isNull(referAndRewards.getExpiryDate())
            ? dateTimeUtils.getExpireDateIfNull(referAndRewards.getCreatedOn(),
            loggerUtils, propertiesConfig.getRewardsExpiredMaxDay()) :  referAndRewards.getExpiryDate();

        boolean isExpiredRewards = dateTimeUtils.isExpiredRewards(new Date(), rewardExpiredDate);
        boolean isRedeemed = !isExpiredRewards;

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG,
            "unlockRewardById :: Processing reward ID: {}", referAndRewards.getId());

        int result = referAndRewardRepository.updateRewardStatusById(StringConstants.UNLOCK_REWARD,
            isRedeemed, referAndRewards.getId());

        if (result > 0) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "User UnlockRewardStatus updated for the Mobile number :: {} and count ::  {} ",
                referAndRewards.getMobileNumber(), result);
        }
        return result;
    }

    private void ValidateRreferRewardsId(String referRewardsId) {
        if (referRewardsId == null || !Pattern.matches(ID_PATTERN, referRewardsId)) {
            throw new ValidationException(
                ReferAndRewardDataServiceErrorMessageCodeEnum.REFER_REWARD_ID_NUMERIC);
        }
    }
}