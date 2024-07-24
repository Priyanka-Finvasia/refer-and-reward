package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ExpectationFailedException;
import com.finvasia.common.exceptions.GenericException;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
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
import com.finvasia.refer.reward.data.model.EventRequest;
import com.finvasia.refer.reward.data.model.Payload;
import com.finvasia.refer.reward.data.model.Reward;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import com.google.gson.Gson;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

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

    public ReferAndRewardDataService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
                                     Converter converter, Gson gson, RestUtils restUtils, EncryptDecryptUtil encryptDecryptUtil,
                                     ReferAndRewardRepository referAndRewardRepository,
                                     RandomNumberUtility randomNumberUtility) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.converter = converter;
        this.gson = gson;
        this.restUtils = restUtils;
        this.encryptDecryptUtil = encryptDecryptUtil;
        this.referAndRewardRepository = referAndRewardRepository;
        this.randomNumberUtility = randomNumberUtility;
    }

    @Retryable(retryFor = {HttpClientErrorException.class,
            HttpServerErrorException.class}, maxAttempts = 3, backoff = @Backoff(delay = 500))
    public void processCustomerRequest(CustomerReferAndRewardRequest customerReferAndRewardRequest) {

        String eventType = customerReferAndRewardRequest.getEventType();
        String mobileNumber = customerReferAndRewardRequest.getMobileNumber();
        String requestId = randomNumberUtility.getRandomNumberGenerate();
        Optional<List<ReferAndReward>> referAndRewardOptional = referAndRewardRepository.findByEventTypeAndMobileNumber(
                eventType, mobileNumber);
        if (referAndRewardOptional.isPresent() && !CollectionUtils.isEmpty(referAndRewardOptional.get())) {
            throw new ExpectationFailedException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.ALREADY_PROCESSED_CUSTOMER);
        }
        CustomerProfileRequest customerProfileRequest = new CustomerProfileRequest();
        customerProfileRequest.setRequestId(requestId);
        customerProfileRequest.setUniqueCustomerId(mobileNumber);
        customerProfileRequest.setRegistrationDate(converter.currentDate());
        customerProfileRequest.setCustomerName(customerReferAndRewardRequest.getCustomerName());
        customerProfileRequest.setMobileNumber(mobileNumber);

        CommonReferAndRewardResponse commonReferAndRewardResponse = (CommonReferAndRewardResponse) callIntegrationApi(
                propertiesConfig.getReferAndRewardProcessCustomerApiUrl(), customerProfileRequest,
                CommonReferAndRewardResponse.class, true, true);

        if (checkSuccessCase(commonReferAndRewardResponse)) {
            saveReferAndReward(commonReferAndRewardResponse, mobileNumber,
                    customerReferAndRewardRequest.getEventType(), StringConstants.CUSTOMER_REGISTER,
                    null, null, requestId, false, null);
        } else {
            printError(commonReferAndRewardResponse, mobileNumber, "Process Customer");
        }
    }

    @Retryable(retryFor = {HttpClientErrorException.class,
            HttpServerErrorException.class}, maxAttempts = 3, backoff = @Backoff(delay = 500))
    public void processTransactionRequest(CustomerTransactionRequest customerTransactionRequest) {

        String eventType = customerTransactionRequest.getEventType();
        String mobileNumber = customerTransactionRequest.getMobileNumber();
        String requestId = randomNumberUtility.getRandomNumberGenerate();
        Optional<List<ReferAndReward>> referAndRewardOptional = referAndRewardRepository.findByEventTypeAndMobileNumber(
                eventType, mobileNumber);
        if (referAndRewardOptional.isPresent() && !CollectionUtils.isEmpty(referAndRewardOptional.get())) {
            throw new GenericException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.ALREADY_PROCESSED_TRANSACTION);
        }
        TransactionRequest transactionRequest = new TransactionRequest();
        transactionRequest.setRequestId(requestId);
        transactionRequest.setUniqueCustomerId(customerTransactionRequest.getMobileNumber());
        transactionRequest.setTransactionAmount(customerTransactionRequest.getTransactionAmount());
        transactionRequest.setTransactionDate(converter.currentDate());
        transactionRequest.setTransactionType(customerTransactionRequest.getTransactionType());
        transactionRequest.setTransactionId(customerTransactionRequest.getTransactionId());
        transactionRequest.setProduct(customerTransactionRequest.getTransactionSubType());
        CommonReferAndRewardResponse commonReferAndRewardResponse = (CommonReferAndRewardResponse) callIntegrationApi(
                propertiesConfig.getReferAndRewardProcessTransactionApiUrl(), transactionRequest,
                CommonReferAndRewardResponse.class, true, true);

        if (checkSuccessCase(commonReferAndRewardResponse)) {
            saveReferAndReward(commonReferAndRewardResponse, mobileNumber,
                    customerTransactionRequest.getEventType(), StringConstants.TRANSACTION_PROCESS,
                    null, null, requestId, false, null);
        } else {
            printError(commonReferAndRewardResponse, mobileNumber, "Process Transaction");
        }
    }

    @Retryable(retryFor = {HttpClientErrorException.class,
            HttpServerErrorException.class}, maxAttempts = 3, backoff = @Backoff(delay = 500))
    public void processEventRequest(CustomerEventRequest customerEventRequest) {
        // Extracting request details
        String eventType = customerEventRequest.getEventType();
        String mobileNumber = customerEventRequest.getMobileNumber();
        String fipId = customerEventRequest.getFipId();
        String accountNumber = customerEventRequest.getAccountNumber();
        String requestId = randomNumberUtility.getRandomNumberGenerate();
        boolean isEligibleForReferAndReward = false;

        // Logging the received request details
        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Processing event request: eventType={}, mobileNumber={}, fipId={}, accountNumber={}, requestId={}",
                eventType, mobileNumber, fipId, accountNumber, requestId);

        // Fetch existing ReferAndReward records for the given event type and mobile number
        // Initialize the list to hold existing records
        List<ReferAndReward> referAndRewards = referAndRewardRepository.findByEventTypeAndMobileNumber(
                eventType, mobileNumber).orElse(Collections.emptyList());

        // Check if the event has already been processed for the given fipId and accountNumber
        for (ReferAndReward referAndReward : referAndRewards) {
            if (referAndReward.getFipId().equals(fipId) && referAndReward.getAccountNumber()
                    .equals(accountNumber)) {
                loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                        "Event already processed for fipId={}, accountNumber={}", fipId, accountNumber);
                throw new GenericException(
                        ReferAndRewardDataServiceErrorMessageCodeEnum.ALREADY_PROCESSED_EVENT);
            }
        }

        // Determine eligibility for Refer and Reward
        if (referAndRewards.size() == 2) {
            isEligibleForReferAndReward = true;
        } else {
            saveReferAndReward(null, mobileNumber, eventType, StringConstants.EVENT_PROCESS, fipId,
                    accountNumber, requestId, false, null);
        }

        // Handle eligible events
        if (isEligibleForReferAndReward) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO,
                    "Customer is eligible for Refer and Reward: mobileNumber={}, eventType={}",
                    mobileNumber, eventType);

            EventRequest eventRequest = new EventRequest(requestId, mobileNumber,
                    converter.currentDate(), customerEventRequest.getActivityId(), eventType, "SA");

            ReferAndReward referAndReward = saveReferAndReward(null, mobileNumber, eventType,
                    StringConstants.EVENT_PROCESS,
                    fipId, accountNumber, requestId, false, null);

            CommonReferAndRewardResponse commonReferAndRewardResponse = (CommonReferAndRewardResponse) callIntegrationApi(
                    propertiesConfig.getReferAndRewardProcessEventApiUrl(), eventRequest,
                    CommonReferAndRewardResponse.class, true, true);

            if (checkSuccessCase(commonReferAndRewardResponse)) {
                saveReferAndReward(commonReferAndRewardResponse, mobileNumber, eventType,
                        StringConstants.EVENT_PROCESS,
                        fipId, accountNumber, requestId, true, referAndReward);
            } else {
                loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                        "Failed to process event: mobileNumber={}, failureReason={}", mobileNumber,
                        commonReferAndRewardResponse.getPayload().getFailureReason());
                printError(commonReferAndRewardResponse, mobileNumber, "Process Event");
            }
        }

    }

    private ReferAndReward saveReferAndReward(
            CommonReferAndRewardResponse commonReferAndRewardResponse,
            String mobileNumber, String eventType, String requestType, String fipId,
            String accountNumber, String requestId, boolean isEligibleForReferAndReward,
            ReferAndReward existingReferAndReward) {
        ReferAndReward referAndReward = null;
        if(existingReferAndReward != null){
            referAndReward = existingReferAndReward;
        }else{
            referAndReward = new ReferAndReward();
        }

        // Log the initiation of saving a Refer and Reward record
        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Saving Refer and Reward: mobileNumber={}, eventType={}, requestType={}, fipId={}, accountNumber={}, requestId={}, isEligibleForReferAndReward={}",
                mobileNumber, eventType, requestType, fipId, accountNumber, requestId,
                isEligibleForReferAndReward);

        // If no response, create a new ReferAndReward with basic information
        if (commonReferAndRewardResponse == null) {
            referAndReward.setMobileNumber(mobileNumber);
            referAndReward.setEventType(eventType);
            referAndReward.setRequestId(requestId);

            if (fipId != null && accountNumber != null) {
                referAndReward.setFipId(fipId);
                referAndReward.setAccountNumber(accountNumber);
            }

            referAndReward.setUpdatedBy(StringConstants.UPDATED_BY);
            referAndReward.setCreatedBy(StringConstants.UPDATED_BY);
            referAndReward.setRequestType(requestType);
            referAndReward.setEligibleForReferAndReward(isEligibleForReferAndReward);
        } else {
            // Extract payload details from the response
            Payload payload = commonReferAndRewardResponse.getPayload();

            if (payload !=null && payload.getRewards() != null && !payload.getRewards().isEmpty()) {
                Reward reward = payload.getRewards().get(0);

                referAndReward.setMobileNumber(mobileNumber);
                referAndReward.setEventType(eventType);
                referAndReward.setRequestId(requestId);

                if (fipId != null && accountNumber != null) {
                    referAndReward.setFipId(fipId);
                    referAndReward.setAccountNumber(accountNumber);
                }

                referAndReward.setUpdatedBy(StringConstants.UPDATED_BY);
                referAndReward.setCreatedBy(StringConstants.UPDATED_BY);
                referAndReward.setRequestType(requestType);

                referAndReward.setDenomination(reward.getDenomination());
                referAndReward.setAccrualDate(
                        converter.convertRewardReferDate(reward.getAccrualDate()));
                referAndReward.setExpiryDate(
                        converter.convertRewardReferDate(reward.getExpiryDate()));
                referAndReward.setPointStatus(reward.getPointStatus());
                referAndReward.setOfferId(reward.getOfferId());
                referAndReward.setRewardType(reward.getKind());
                referAndReward.setCurrency(reward.getCurrency());
                referAndReward.setCurrencyValue(reward.getCurrencyValue());
                referAndReward.setEligibleForReferAndReward(isEligibleForReferAndReward);
            }
        }

        // Save the ReferAndReward record
        referAndRewardRepository.save(referAndReward);

        // Log the successful save operation
        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Refer and Reward record saved successfully for mobileNumber={}, requestId={}",
                mobileNumber, requestId);
        return referAndReward;
    }

    private boolean checkSuccessCase(CommonReferAndRewardResponse commonReferAndRewardResponse) {
        return commonReferAndRewardResponse != null && String.valueOf(
                commonReferAndRewardResponse.getResponseCode()).equals(StringConstants.HTTP_SUCCESS);
    }


    private void printError(CommonReferAndRewardResponse commonReferAndRewardResponse,
                            String mobileNumber, String process) {
        loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                process + " failed due to {} for mobile number {}",
                commonReferAndRewardResponse.getMessage(), mobileNumber);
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
        // Prepare HTTP entity with appropriate headers and body
        HttpEntity<String> httpEntity = prepareHttpEntityForAPI(requestBody, authTokenHeaderSkip,
                encryptedBody);

        // Log API call initiation
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Calling integration API at: {}", apiUrl);

        // Make the API call and retrieve the response
        ResponseEntity<String> responseEntity = restUtils.callRestApiGetResponseEntity(
                HttpMethod.POST, apiUrl, httpEntity.getHeaders(), httpEntity.getBody(),
                ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR);

        // Log complete response from the integration API
        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Complete response from integration API: {}", responseEntity);

        // Handle successful response (2xx status codes)
        if (responseEntity.getStatusCode().is2xxSuccessful()) {
            String responseBody = responseEntity.getBody();

            // Validate presence of response body
            if (responseBody == null) {
                throw new ValidationException(
                        ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
            }

            // Decrypt and verify response if authentication header was skipped
            if (authTokenHeaderSkip) {
                String decryptedResponse = decryptAndVerifyResponse(responseBody);
                if (decryptedResponse == null) {
                    throw new ValidationException(
                            ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
                }
                return converter.convertJsonToObject(decryptedResponse, responseClass);
            }

            // Convert JSON response to specified response class
            return converter.convertJsonToObject(responseBody, responseClass);
        } else {
            // Handle unsuccessful API call
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                    "ERROR: calling integration API at: {}. Error details: {}", apiUrl);
            throw new ValidationException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
        }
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

}