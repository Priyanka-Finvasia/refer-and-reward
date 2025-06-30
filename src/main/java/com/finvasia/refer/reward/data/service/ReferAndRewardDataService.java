package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ExpectationFailedException;
import com.finvasia.common.exceptions.GenericException;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.nbauth.service.AuthS3Service;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.entity.User;
import com.finvasia.nbdb.enums.UpiJourneyStatus;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.nbdb.repository.UserRepository;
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
import com.finvasia.refer.reward.data.dto.ReferAndRewardResult;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;
import com.finvasia.refer.reward.data.dto.TransactionRequest;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.enums.WebEngageEventType;
import com.finvasia.refer.reward.data.model.EventRequest;
import com.finvasia.refer.reward.data.model.Payload;
import com.finvasia.refer.reward.data.model.Reward;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import com.finvasia.refer.reward.data.util.WebEngageEventUtils;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

import static com.finvasia.refer.reward.data.constants.Constants.StringConstants.UPI;
import static com.finvasia.refer.reward.data.constants.Constants.StringConstants.UPI_REGISTRATION_SUCCESSFUL;

@Service
public class ReferAndRewardDataService {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final Converter converter;
    private final RestUtils restUtils;
    private final EncryptDecryptUtil encryptDecryptUtil;
    private final ReferAndRewardRepository referAndRewardRepository;
    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;
    private final RandomNumberUtility randomNumberUtility;
    private final StaticConfig staticConfig;

    private final WebEngageEventUtils webEngageEventUtils;
    private final AuthS3Service authS3Service;
    private final Gson defaultGson;
    private UserRepository userRepository;



    public ReferAndRewardDataService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
                                     Converter converter, RestUtils restUtils, EncryptDecryptUtil encryptDecryptUtil,
                                     ReferAndRewardRepository referAndRewardRepository,
        RewardTransactionDetailRepository rewardTransactionDetailRepository, RandomNumberUtility randomNumberUtility, StaticConfig staticConfig,
        WebEngageEventUtils webEngageEventUtils, AuthS3Service authS3Service, Gson defaultGson, UserRepository userRepository) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.converter = converter;
        this.restUtils = restUtils;
        this.encryptDecryptUtil = encryptDecryptUtil;
        this.referAndRewardRepository = referAndRewardRepository;
        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
        this.randomNumberUtility = randomNumberUtility;
        this.staticConfig = staticConfig;
        this.webEngageEventUtils = webEngageEventUtils;
        this.authS3Service = authS3Service;
        this.defaultGson = defaultGson;
        this.userRepository = userRepository;
    }

    @Retryable(retryFor = {HttpClientErrorException.class,
            HttpServerErrorException.class}, maxAttempts = 3, backoff = @Backoff(delay = 500))
    public void processCustomerRequest(CustomerReferAndRewardRequest customerReferAndRewardRequest) throws javax.xml.bind.ValidationException {
        String eventType = customerReferAndRewardRequest.getEventType();

        String mobileNumber = customerReferAndRewardRequest.getMobileNumber();

        String requestId;

        boolean noNeedToSave = false;
        if (customerReferAndRewardRequest.getRequestId() == null) {
            checkIfAlreadyProcessed(eventType, mobileNumber);
            requestId = randomNumberUtility.getRandomNumberGenerate();
        } else {
            requestId = customerReferAndRewardRequest.getRequestId();
            noNeedToSave = true;
        }

        CustomerProfileRequest customerProfileRequest = createCustomerProfileRequest(customerReferAndRewardRequest, requestId, mobileNumber);

        CommonReferAndRewardResponse commonReferAndRewardResponse = makeApiCall(customerProfileRequest, mobileNumber,propertiesConfig.getReferAndRewardProcessCustomerApiUrl());

        handleReferAndRewardResponse(commonReferAndRewardResponse, mobileNumber,customerReferAndRewardRequest, requestId, StringConstants.CUSTOMER_REGISTER,
                commonReferAndRewardResponse == null, noNeedToSave);
    }
    @Transactional(readOnly = true)
    private void checkIfAlreadyProcessed(String eventType, String mobileNumber) {
        ReferAndReward referAndReward = referAndRewardRepository.findByEventTypeAndMobileNumber(eventType, mobileNumber).orElse(null);

        if (Objects.isNull(referAndReward)) {

            return;
        }
        boolean alreadyProcessed = referAndReward.getTransactionDetailList().stream().anyMatch(RewardTransactionDetail::isEligibleForReferAndReward);

        if (alreadyProcessed) {
            throw new ExpectationFailedException(ReferAndRewardDataServiceErrorMessageCodeEnum.ALREADY_PROCESSED_CUSTOMER);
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

    public CommonReferAndRewardResponse makeApiCall(Object request, String mobileNumber, String apiUrl) {
        try {
            if (staticConfig.isDownTimeEnableForReferAndRewardFlag()) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO,"Down Time flag is on so we are not calling refer and reward api due flag" + staticConfig.isDownTimeEnableForReferAndRewardFlag());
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


    public ReferAndRewardResult processTransactionRequest(CustomerTransactionRequest customerTransactionRequest) throws javax.xml.bind.ValidationException {
        String mobileNumber = customerTransactionRequest.getMobileNumber();
        String requestId;
        System.out.println(customerTransactionRequest);
        boolean noNeedToSave = false;
        if (customerTransactionRequest.getRequestId() == null) {
            requestId = randomNumberUtility.getRandomNumberGenerate();
        } else {
            requestId = customerTransactionRequest.getRequestId();
            noNeedToSave = true;
        }

        TransactionRequest transactionRequest = createTransactionRequest(customerTransactionRequest,
                requestId);

        System.out.println("___"+transactionRequest);
        CommonReferAndRewardResponse commonReferAndRewardResponse = makeApiCall(transactionRequest,
                mobileNumber, propertiesConfig.getReferAndRewardProcessTransactionApiUrl());
        ReferAndRewardResult result = handleReferAndRewardResponse(commonReferAndRewardResponse, mobileNumber,
                customerTransactionRequest, requestId,
                StringConstants.TRANSACTION_PROCESS, commonReferAndRewardResponse == null,
                noNeedToSave);
        if (result != null && result.getEligibilityResponse() != null) {
            return result;
        }
        return null;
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

    public ReferAndRewardResult processEventRequest(CustomerEventRequest customerEventRequest) throws javax.xml.bind.ValidationException {

        String eventType = customerEventRequest.getEventType();
        String mobileNumber = customerEventRequest.getMobileNumber();
        String fipId = customerEventRequest.getFipId();
        String accountNumber = customerEventRequest.getAccountNumber();

        String requestId;
        boolean noNeedToSave = false;
        if (customerEventRequest.getRequestId() == null) {

            if (isEventAlreadyProcessed(eventType, mobileNumber, fipId, accountNumber)) {
                loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                        "Event already processed for fipId={}, accountNumber={}", fipId, accountNumber);
                throw new GenericException(
                        ReferAndRewardDataServiceErrorMessageCodeEnum.ALREADY_PROCESSED_EVENT);
            }
            requestId = randomNumberUtility.getRandomNumberGenerate();
        } else {
            requestId = customerEventRequest.getRequestId();
            noNeedToSave = true;
        }

        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Processing event request: eventType={}, mobileNumber={}, fipId={}, accountNumber={}, requestId={}",
                eventType, mobileNumber, fipId, accountNumber, requestId);

        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Customer is eligible for Refer and Reward: mobileNumber={}, eventType={}",
                mobileNumber, eventType);

        EventRequest eventRequest = createEventRequest(customerEventRequest, requestId, mobileNumber);
        CommonReferAndRewardResponse commonReferAndRewardResponse = makeApiCall(eventRequest, mobileNumber, propertiesConfig.getReferAndRewardProcessEventApiUrl());

        ReferAndRewardResult result = handleReferAndRewardResponse(commonReferAndRewardResponse, mobileNumber,customerEventRequest, requestId, StringConstants.EVENT_PROCESS,commonReferAndRewardResponse == null, noNeedToSave);
        if (result != null && result.getEligibilityResponse() != null) {
            return result;
        }
        return null;
    }

    private boolean isEventAlreadyProcessed(String eventType, String mobileNumber, String fipId,String accountNumber) {
        Optional<ReferAndReward> referAndRewardOptional = referAndRewardRepository.findByEventTypeAndMobileNumber(eventType,mobileNumber);

        if(referAndRewardOptional.isEmpty()){

            loggerUtils.printLogStatement(LogLevelEnum.INFO,"No Reward Found By event_type: {} | mobileNumber={}", eventType, mobileNumber);

            return false;
        }
        long rewardId = referAndRewardOptional.get().getId();

        List<RewardTransactionDetail> transactionDetailList = rewardTransactionDetailRepository.findByRewardId(rewardId);

        if(CollectionUtils.isEmpty(transactionDetailList)){

            loggerUtils.printLogStatement(LogLevelEnum.INFO,"No Reward Transaction Details Found By Reward : {}", eventType, mobileNumber);

            return false;
        }
        return transactionDetailList.stream().anyMatch(rewardDetail -> fipId.equalsIgnoreCase(rewardDetail.getFipId()) && accountNumber.equalsIgnoreCase(rewardDetail.getAccountNumber()) && !rewardDetail.isEligibleForReferAndReward());
    }

    private EventRequest createEventRequest(CustomerEventRequest customerEventRequest,String requestId, String mobileNumber) {

        return new EventRequest(requestId, mobileNumber, converter.currentDate(), customerEventRequest.getActivityId(), customerEventRequest.getEventType(),  "SA");
    }

    private ReferAndRewardResult handleReferAndRewardResponse(CommonReferAndRewardResponse commonReferAndRewardResponse, String mobileNumber,Object request, String requestId,
            String eventProcess, boolean handleExceptionCase, boolean noNeedToSave) throws javax.xml.bind.ValidationException {

        if (commonReferAndRewardResponse != null) {

            String responseCode = String.valueOf(commonReferAndRewardResponse.getResponseCode());

            if (StringConstants.HTTP_SUCCESS.equals(responseCode)) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO,"SUCCESS response received for mobileNumber={}, success Response={}", mobileNumber, commonReferAndRewardResponse);
            } else {
                String failureReason = commonReferAndRewardResponse.getPayload() != null ? commonReferAndRewardResponse.getPayload().getFailureReason() : "Unknown reason";

                loggerUtils.printLogStatement(LogLevelEnum.ERROR,"Failed to process event: mobileNumber={}, failureReason={}", mobileNumber, failureReason);
            }
        }

       ReferAndRewardResult referAndRewardResult =  saveReferAndReward(commonReferAndRewardResponse, mobileNumber, eventProcess, requestId, handleExceptionCase, request, noNeedToSave);
        String eventType = null;

        if (request instanceof CustomerTransactionRequest transactionRequest) {
            eventType = transactionRequest.getEventType();
        } else if (request instanceof CustomerEventRequest eventRequest) {
            eventType = eventRequest.getEventType();
        }
        if (UPI.equalsIgnoreCase(eventType) || UPI_REGISTRATION_SUCCESSFUL.equalsIgnoreCase(eventType)) {
            return referAndRewardResult;
        }
        return null;
    }


    private ReferAndRewardResult saveReferAndReward(CommonReferAndRewardResponse commonReferAndRewardResponse, String mobileNumber, String requestType, String requestId, boolean handleExceptionCase, Object request, boolean noNeedToSave) throws javax.xml.bind.ValidationException {
        RewardTransactionDetail rewardTransactionDetail;
        if (noNeedToSave) {
            rewardTransactionDetail = rewardTransactionDetailRepository.findByRequestId(requestId).orElseGet(RewardTransactionDetail::new);
        } else {
            rewardTransactionDetail = new RewardTransactionDetail();
        }
        loggerUtils.printLogStatement(LogLevelEnum.INFO,"Saving Refer and Reward: mobileNumber={}, eventType={}, requestType={}, fipId={}, accountNumber={}, requestId={}",
                mobileNumber, requestType, requestType, null, null, requestId);
        String eventType = null;
        String transactionType = null;
        double transactionAmount = 0.0;
        RewardEventResponse eligibilityResponse= null;

        rewardTransactionDetail.setRequestId(requestId);

        if (request instanceof CustomerReferAndRewardRequest customerRequest) {
            rewardTransactionDetail.setCustomerName(customerRequest.getCustomerName());
           eventType = customerRequest.getEventType();

        } else if (request instanceof CustomerTransactionRequest transactionRequest) {
            transactionType = transactionRequest.getTransactionType();
            transactionAmount = transactionRequest.getTransactionAmount();
            rewardTransactionDetail.setTransactionAmount(BigDecimal.valueOf(transactionAmount));
            rewardTransactionDetail.setTransactionType(transactionType);
            rewardTransactionDetail.setTransactionSubType(transactionRequest.getTransactionSubType());
            rewardTransactionDetail.setTransactionId(transactionRequest.getTransactionId());
            eventType = transactionRequest.getEventType();

        } else if (request instanceof CustomerEventRequest eventRequest) {
            rewardTransactionDetail.setActivityId(eventRequest.getActivityId());
             eventType = eventRequest.getEventType();
            rewardTransactionDetail.setFipId(eventRequest.getFipId());
            rewardTransactionDetail.setAccountNumber(eventRequest.getAccountNumber());
        } else {
            loggerUtils.printLogStatement(LogLevelEnum.WARN, "Unknown request type received: {}",
                    request.getClass().getName());
        }

        if (commonReferAndRewardResponse != null) {
            Payload payload = commonReferAndRewardResponse.getPayload();

            if (payload != null && payload.getRewards() != null && !payload.getRewards().isEmpty()) {
                Reward reward = payload.getRewards().get(0);

                rewardTransactionDetail.setDenomination(reward.getDenomination());
                rewardTransactionDetail.setAccrualDate(converter.convertRewardReferDate(reward.getAccrualDate()));
                rewardTransactionDetail.setExpiryDate(converter.convertRewardReferDate(reward.getExpiryDate()));
                rewardTransactionDetail.setPointStatus(reward.getPointStatus());
                rewardTransactionDetail.setOfferId(reward.getOfferId());
                rewardTransactionDetail.setRewardType(reward.getKind());
                rewardTransactionDetail.setCurrency(reward.getCurrency());
                rewardTransactionDetail.setCurrencyValue(reward.getCurrencyValue());
            }
            rewardTransactionDetail.setEligibleForRetry(false);
        } else {
            rewardTransactionDetail.setEligibleForRetry(handleExceptionCase);
        }
        ReferAndReward referAndReward =  referAndRewardRepository.findByEventTypeAndMobileNumber(eventType,mobileNumber).orElseGet(ReferAndReward::new);

        referAndReward.setMobileNumber(mobileNumber);

        referAndReward.setRequestType(requestType);

        referAndReward.setBalance(BigDecimal.ZERO);

        referAndReward.setEventType(eventType);

        List<RewardTransactionDetail> transactionDetailList = new ArrayList<>();
        transactionDetailList.add(rewardTransactionDetail);
        referAndReward.setTransactionDetailList(transactionDetailList);
        rewardTransactionDetail.setReward(referAndReward);
        referAndRewardRepository.save(referAndReward);

        sendWebEngageEvent(referAndReward);
        loggerUtils.printLogStatement(LogLevelEnum.INFO,"Refer and Reward record saved successfully for mobileNumber={}, requestId={}", mobileNumber, requestId);

        if(request instanceof CustomerTransactionRequest transactionRequest) {
            checkTpapRewardEligibility(mobileNumber, eventType,transactionRequest.getTransactionType(), Double.valueOf(transactionRequest.getTransactionAmount()));
        }
        if(eventType.equalsIgnoreCase(UPI) || eventType.equalsIgnoreCase(UPI_REGISTRATION_SUCCESSFUL))
        {
             eligibilityResponse = checkTpapRewardEligibility(
                    mobileNumber,
                    eventType,
                    transactionType != null ? transactionType : "",
                    transactionAmount
            );
        }
        return new ReferAndRewardResult(referAndReward,eligibilityResponse);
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
            case SA_AGGREGATOR -> webEngageEventUtils.checkAndSendAggregatorEvent(mobileNumber);
            case FULL_KYC_COMPLETION ->webEngageEventUtils.sendLkycCompletionEvent(mobileNumber);
        }
    }

    private String decryptAndVerifyResponse(String bodyValue) {

        String decryptedResponse = encryptDecryptUtil.decryption(bodyValue, propertiesConfig.getEncryptionDecryptionSecretKeyIv(),propertiesConfig.getEncryptionDecryptionSecretKey());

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

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Calling integration API at: {}", apiUrl);

        HttpEntity<String> httpEntity = prepareHttpEntityForAPI(requestBody, authTokenHeaderSkip,
                encryptedBody);

        ResponseEntity<String> responseEntity;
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

            return authTokenHeaderSkip ? handleDecryptedResponse(responseBody, responseClass)
                    : convertResponse(responseBody, responseClass);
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


    private HttpEntity<String> prepareHttpEntityForAPI(Object requestBody,
                                                       boolean authTokenHeaderSkip, boolean encryptedBody) {

        String finalRequestBody = converter.convertJsonToObject(requestBody);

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

    private RewardEventResponse checkTpapRewardEligibility(String mobileNumber, String eventType, String transactionType, Double transactionAmount ) throws javax.xml.bind.ValidationException {
        ReferAndReward referAndReward = referAndRewardRepository.findByEventTypeAndMobileNumber(eventType,mobileNumber).orElse(null);

        User user = userRepository.findByMobileNumber(referAndReward.getMobileNumber())
                .orElseThrow(() -> new javax.xml.bind.ValidationException("user not found", referAndReward.getMobileNumber()));

        LocalDateTime now = LocalDateTime.now();
        Date startDate = Date.from(now.withDayOfMonth(1).with(LocalTime.MIN).atZone(ZoneId.systemDefault()).toInstant());
        Date endDate = Date.from(now.atZone(ZoneId.systemDefault()).toInstant());

        long rewardId = referAndReward.getId();


        if (UPI_REGISTRATION_SUCCESSFUL.equalsIgnoreCase(eventType)) {
            String upiStatus = user.getUpiJourneyStatus();
            if (!UpiJourneyStatus.DE_REGISTERED.getStatus().equals(upiStatus) ||
                    !UpiJourneyStatus.COMPLETED.getStatus().equals(upiStatus)) {
                return new RewardEventResponse(true);
            }
        }

        boolean isP2POrP2M = "P2P".equalsIgnoreCase(transactionType) || "P2M".equalsIgnoreCase(transactionType);
        boolean isHighValue = transactionAmount >= 500;

        if (isP2POrP2M || isHighValue) {
            int totalTxn = rewardTransactionDetailRepository.countByRewardIdAndTransactionType(rewardId, transactionType);
            com.finvasia.nbdb.model.ReferAndReward.P2PAndP2MCount txnCounts = rewardTransactionDetailRepository.countP2PAndP2MThisMonth(rewardId, startDate, endDate);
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