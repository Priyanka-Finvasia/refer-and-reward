package com.finvasia.refer.reward.data.service;

import static com.finvasia.refer.reward.data.service.RewardEventStaticConfig.ALLOWED_EVENTS;

import com.finvasia.common.dto.reward.RewardEventResponse;
import com.finvasia.common.enums.BankingRewardEnum;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.enums.OnboardingRewardEnum;
import com.finvasia.common.enums.TpapRewardEnum;
import com.finvasia.common.enums.WebEngageEventsEnum;
import com.finvasia.common.exceptions.GenericException;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.DateUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RefereeDetails;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.model.rr.LkycEventData;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.config.StaticConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.AuthTokenRequest;
import com.finvasia.refer.reward.data.dto.AuthTokenResponse;
import com.finvasia.refer.reward.data.dto.CommonReferAndRewardResponse;
import com.finvasia.refer.reward.data.dto.CustomerEventRequest;
import com.finvasia.refer.reward.data.dto.CustomerProfileRequest;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.dto.CustomerTransactionRequest;
import com.finvasia.refer.reward.data.dto.ReferAndRewardResult;
import com.finvasia.refer.reward.data.dto.TransactionRequest;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.enums.WebEngageEventType;
import com.finvasia.refer.reward.data.model.EventRequest;
import com.finvasia.refer.reward.data.model.Payload;
import com.finvasia.refer.reward.data.model.Reward;
import com.finvasia.refer.reward.data.model.WebEngageEvent;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import com.google.gson.Gson;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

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
    private final RewardEligibilityService rewardEligibilityService;
    private final Map<String, Object> referAndRewardFileMap;
    private final RewardAsyncService rewardAsyncService;
    private final ReferralRewardService referralRewardService;
    private final ProcessCustomerService processCustomerService;
    private final Gson gson;
    private final RewardUpiService rewardUpiService;

    public ReferAndRewardDataService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
            Converter converter, RestUtils restUtils, EncryptDecryptUtil encryptDecryptUtil,
            ReferAndRewardRepository referAndRewardRepository,
            RewardTransactionDetailRepository rewardTransactionDetailRepository,
            RandomNumberUtility randomNumberUtility, StaticConfig staticConfig,
            RewardEligibilityService rewardEligibilityService,
            @Qualifier("referAndRewardData") Map<String, Object> referAndRewardFileMap,
            @Lazy RewardAsyncService rewardAsyncService, ReferralRewardService referralRewardService,
            @Lazy ProcessCustomerService processCustomerService, Gson gson, RewardUpiService rewardUpiService
    ) {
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
        this.rewardEligibilityService = rewardEligibilityService;
        this.referAndRewardFileMap = referAndRewardFileMap;
        this.rewardAsyncService = rewardAsyncService;
        this.referralRewardService = referralRewardService;
        this.processCustomerService = processCustomerService;
        this.gson = gson;
        this.rewardUpiService = rewardUpiService;
    }

    @Retryable(retryFor = {HttpClientErrorException.class,
            HttpServerErrorException.class}, maxAttempts = 3, backoff = @Backoff(delay = 500))
    public boolean processCustomerRequest(CustomerReferAndRewardRequest customerReferAndRewardRequest) {

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "processCustomerRequest :: customerReferAndRewardRequest :: {}", customerReferAndRewardRequest);

        String eventType = customerReferAndRewardRequest.getEventType();
        String mobileNumber = customerReferAndRewardRequest.getMobileNumber();
        String requestId = customerReferAndRewardRequest.getRequestId();

        boolean alreadySaved = StringUtils.hasText(requestId);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "processCustomerRequest :: alreadySaved :: {}", alreadySaved);

        if (!alreadySaved) {
            if (rewardEligibilityService.checkIfAlreadyProcessed(eventType, mobileNumber)) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "processCustomerRequest :: no need to process customer as it is already processed :: eventType :: {}, mobileNumber :: {}", eventType, mobileNumber);

                return false;
            }
            requestId = randomNumberUtility.getRandomNumberGenerate();
        }

        CustomerProfileRequest customerProfileRequest = createCustomerProfileRequest(customerReferAndRewardRequest, requestId, mobileNumber);

        RefereeDetails refereeDetails = referralRewardService.checkIfReferralApplicable(customerProfileRequest);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "processCustomerRequest :: customerProfileRequest :: {}", customerProfileRequest);

        CommonReferAndRewardResponse commonReferAndRewardResponse = callVendorApi(customerProfileRequest, mobileNumber, propertiesConfig.getReferAndRewardProcessCustomerApiUrl());

        if (!checkIfSuccess(commonReferAndRewardResponse, mobileNumber)) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR, "Failed to process event: vendor api response is null : mobileNumber={}", mobileNumber);
            return false;
        }
        if (Objects.nonNull(refereeDetails)) {
            referralRewardService.markReferralCodeAsUsed(refereeDetails);
        }

        saveReferAndReward(commonReferAndRewardResponse, mobileNumber, StringConstants.CUSTOMER_REGISTER, requestId, Objects.isNull(commonReferAndRewardResponse), customerReferAndRewardRequest, alreadySaved);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "processCustomerRequest :: execution completed : customerReferAndRewardRequest {}", customerReferAndRewardRequest);
        return true;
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

    public CommonReferAndRewardResponse callVendorApi(Object request, String mobileNumber, String apiUrl) {

        if (staticConfig.isDownTimeEnableForReferAndRewardFlag()) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Down Time flag is on so we are not calling refer and reward api due flag" + staticConfig.isDownTimeEnableForReferAndRewardFlag());
            return null;
        }

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "callVendorApi :: user :: {}, apiUrl :: {} vendor Request json : {}", mobileNumber, apiUrl,gson.toJson(request));

        return callIntegrationApi(apiUrl, request, CommonReferAndRewardResponse.class, true, true);

    }


    public ReferAndRewardResult processTransactionRequest(CustomerTransactionRequest customerTransactionRequest) {
        String mobileNumber = customerTransactionRequest.getMobileNumber();
        processCustomerService.checkAndProcessNewCustomerForReferAndReward(mobileNumber, propertiesConfig.getEventTypeList());
        String requestId;
        boolean noNeedToSave = false;
        if (customerTransactionRequest.getRequestId() == null) {
            requestId = randomNumberUtility.getRandomNumberGenerate();
        } else {
            requestId = customerTransactionRequest.getRequestId();
            noNeedToSave = true;
        }

        TransactionRequest transactionRequest = createTransactionRequest(customerTransactionRequest,
                requestId);

//        CommonReferAndRewardResponse commonReferAndRewardResponse = callVendorApi(transactionRequest,
//                mobileNumber, propertiesConfig.getReferAndRewardProcessTransactionApiUrl());
        String response = "{\n" +
                "    \"responseCode\": 200,\n" +
                "    \"message\": \"Data processed successfully\",\n" +
                "    \"payload\": {\n" +
                "        \"requestId\": \"vYdx9iys15fz\",\n" +
                "        \"rewards\": [\n" +
                "            {\n" +
                "                \"denomination\": 30,\n" +
                "                \"accrualDate\": \"10Sep2025\",\n" +
                "                \"expiryDate\": \"10Sep2028\",\n" +
                "                \"pointStatus\": \"PROVISIONAL\",\n" +
                "                \"offerId\": \"FINFUTECH_WELCOME_BONUS_ON_FIRST_PAYMENT_V2\",\n" +
                "                \"kind\": \"POINT\",\n" +
                "                \"currency\": \"INR\",\n" +
                "                \"currencyValue\": 30\n" +
                "            }\n" +
                "        ]\n" +
                "    },\n" +
                "    \"errors\": null\n" +
                "}";

        CommonReferAndRewardResponse commonReferAndRewardResponse = converter.convertJsonToObject(response, CommonReferAndRewardResponse.class);
        return handleReferAndRewardResponse(commonReferAndRewardResponse, mobileNumber, customerTransactionRequest, requestId, StringConstants.TRANSACTION_PROCESS, commonReferAndRewardResponse == null,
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
        if(propertiesConfig.isRangeParameterEnable()){
            transactionRequest.setRange("f");
        }
        return transactionRequest;
    }

    public ReferAndRewardResult processEventRequest(CustomerEventRequest customerEventRequest) {

        String eventType = customerEventRequest.getEventType();
        String mobileNumber = customerEventRequest.getMobileNumber();
        String fipId = customerEventRequest.getFipId();
        String accountNumber = customerEventRequest.getAccountNumber();
        processCustomerService.checkAndProcessNewCustomerForReferAndReward(mobileNumber, propertiesConfig.getEventTypeList());
        String requestId;
        boolean noNeedToSave = false;
        if (customerEventRequest.getRequestId() == null) {

            if (isEventAlreadyProcessed(eventType, mobileNumber, fipId, accountNumber)) {
                loggerUtils.printLogStatement(LogLevelEnum.ERROR, "Event already processed for fipId={}, accountNumber={}", fipId, accountNumber);
                throw new GenericException(ReferAndRewardDataServiceErrorMessageCodeEnum.ALREADY_PROCESSED_EVENT);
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
        CommonReferAndRewardResponse commonReferAndRewardResponse = callVendorApi(eventRequest, mobileNumber, propertiesConfig.getReferAndRewardProcessEventApiUrl());

        return handleReferAndRewardResponse(commonReferAndRewardResponse, mobileNumber, customerEventRequest, requestId, StringConstants.EVENT_PROCESS, commonReferAndRewardResponse == null, noNeedToSave);

    }

    private boolean isEventAlreadyProcessed(String eventType, String mobileNumber, String fipId, String accountNumber) {
        Optional<ReferAndReward> referAndRewardOptional = referAndRewardRepository.findByEventTypeAndMobileNumber(eventType, mobileNumber);

        if (referAndRewardOptional.isEmpty()) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Found By event_type: {} | mobileNumber={}", eventType, mobileNumber);

            return false;
        }
        long rewardId = referAndRewardOptional.get().getId();

        List<RewardTransactionDetail> transactionDetailList = rewardTransactionDetailRepository.findByRewardId(rewardId);

        if (CollectionUtils.isEmpty(transactionDetailList)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Transaction Details Found By Reward : {}", eventType, mobileNumber);

            return false;
        }
        if (!BankingRewardEnum.PAYEE_ADDITION.getValue().equalsIgnoreCase(eventType)) {
            return transactionDetailList.stream().anyMatch(rewardDetail -> fipId.equalsIgnoreCase(rewardDetail.getFipId()) && accountNumber.equalsIgnoreCase(rewardDetail.getAccountNumber()) && !rewardDetail.isEligibleForRetry());
        }
        return false;
    }

    private EventRequest createEventRequest(CustomerEventRequest customerEventRequest, String requestId,
            String mobileNumber) {

        return new EventRequest(requestId, mobileNumber, converter.currentDate(), customerEventRequest.getActivityId(), customerEventRequest.getEventType(), "SA",null);
    }

    private boolean checkIfSuccess(CommonReferAndRewardResponse commonReferAndRewardResponse, String userMobileNumber) {

        if (commonReferAndRewardResponse != null) {

            String responseCode = String.valueOf(commonReferAndRewardResponse.getResponseCode());

            if (StringConstants.HTTP_SUCCESS.equals(responseCode)) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "SUCCESS response received for user :: {}, success Response={}", userMobileNumber, commonReferAndRewardResponse);
                return true;
            }

            String failureReason = Objects.nonNull(commonReferAndRewardResponse.getPayload()) && Objects.nonNull(commonReferAndRewardResponse.getPayload().getFailureReason()) ? commonReferAndRewardResponse.getPayload().getFailureReason() : "Unknown reason";

            loggerUtils.printLogStatement(LogLevelEnum.ERROR, "Failed to process event: mobileNumber={}, failureReason={}", userMobileNumber, failureReason);

        }

        return false;
    }

    private ReferAndRewardResult handleReferAndRewardResponse(CommonReferAndRewardResponse commonReferAndRewardResponse,
            String mobileNumber, Object request, String requestId,
            String eventProcess, boolean handleExceptionCase, boolean alreadySaved) {

        checkIfSuccess(commonReferAndRewardResponse, mobileNumber);

        ReferAndRewardResult referAndRewardResult = saveReferAndReward(commonReferAndRewardResponse, mobileNumber, eventProcess, requestId, handleExceptionCase, request, alreadySaved);

        String eventType = (request instanceof CustomerEventRequest eventRequest) ? eventRequest.getEventType() : (request instanceof CustomerTransactionRequest transactionRequest) ? transactionRequest.getEventType() : null;

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Request Event type : {} ", eventType);
        return eventType != null && ALLOWED_EVENTS.stream().anyMatch(eventType::equalsIgnoreCase) ? referAndRewardResult : null;
    }


    private ReferAndRewardResult saveReferAndReward(CommonReferAndRewardResponse commonReferAndRewardResponse,
            String mobileNumber, String requestType, String requestId, boolean handleExceptionCase, Object request,
            boolean alreadySaved) {

        String eventType = null;
        String transactionType = null;
        double transactionAmount = 0.0;
        String subTransactionType = null;
        RewardEventResponse eligibilityResponse = null;

        RewardTransactionDetail rewardTransactionDetail = getOrCreateRewardTransactionDetail(alreadySaved, requestId);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Saving Refer and Reward: mobileNumber={},  requestType={},requestId={}",
                mobileNumber, requestType, requestId);

        rewardTransactionDetail.setRequestId(requestId);

        if (request instanceof CustomerReferAndRewardRequest customerRequest) {
            eventType = handleCustomerRequest(customerRequest, rewardTransactionDetail);

        } else if (request instanceof CustomerTransactionRequest transactionRequest) {
            transactionType = transactionRequest.getTransactionType();
            subTransactionType = transactionRequest.getTransactionSubType();
            transactionAmount = transactionRequest.getTransactionAmount();
            eventType = handleTransactionRequest(transactionRequest, rewardTransactionDetail);

        } else if (request instanceof CustomerEventRequest eventRequest) {
            eventType = handleEventRequest(eventRequest, rewardTransactionDetail);
        } else {
            loggerUtils.printLogStatement(LogLevelEnum.WARN, "Unknown request type received: {}",
                    request.getClass().getName());
        }
        updateRewardTransactionDetail(commonReferAndRewardResponse, rewardTransactionDetail, handleExceptionCase);

        ReferAndReward referAndReward = fetchReferAndRewardObject(eventType, mobileNumber, requestType);

        addTransactionDetailList(eventType, referAndReward, rewardTransactionDetail);

        ReferAndReward reward = referAndRewardRepository.save(referAndReward);

        rewardEligibilityService.assignRewardMessageId(reward, subTransactionType, transactionAmount);

        handleRewardEligibilityForPayeeAddition(referAndReward);

        sendWebEngageEvent(referAndReward, rewardTransactionDetail);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Refer and Reward record saved successfully for mobileNumber={}, requestId={}", mobileNumber, requestId);

        if (TpapRewardEnum.UPI.getValue().equalsIgnoreCase(eventType)) {
            eligibilityResponse = rewardUpiService.getUpiReward(reward.getTransactionDetailList().get(0), mobileNumber, eventType);
        }else {
             eligibilityResponse = getEligibilityResponse(eventType, referAndReward, transactionType, transactionAmount);
        }
        return new ReferAndRewardResult(referAndReward, eligibilityResponse);
    }


    private void sendWebEngageEvent(ReferAndReward referAndReward, RewardTransactionDetail rewardTransactionDetail) {

        WebEngageEventType webEngageEventType = WebEngageEventType.fromString(referAndReward.getEventType());

        if (Objects.isNull(webEngageEventType)) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No webEngageEventType found ");
            return;
        }
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "sending webEngageEvent :: {} ", webEngageEventType);
        switch (webEngageEventType) {
            case SA_AGGREGATOR -> checkAndSendAggregatorEvent(rewardTransactionDetail, referAndReward);
            case FULL_KYC_COMPLETION -> sendLkycCompletionEvent(rewardTransactionDetail, referAndReward);
        }
    }


    public void checkAndSendAggregatorEvent(RewardTransactionDetail rewardTransactionDetail,
            ReferAndReward referAndReward) {
        int linkedAccounts = rewardTransactionDetailRepository.countByReward(referAndReward);

        String mimiMumBankAccountLinked = (String) referAndRewardFileMap.get("bankAccountsLinked");

        if (linkedAccounts >= Integer.parseInt(mimiMumBankAccountLinked)) {

            sendWebEngageEvent(Constants.TriggerCriteriaConstants.ACCOUNT_AGGREGATOR, rewardTransactionDetail);
        }
    }

    public void sendLkycCompletionEvent(RewardTransactionDetail rewardTransactionDetail,
            ReferAndReward referAndReward) {
        LkycEventData lkycEventData = referAndRewardRepository.getFullKycAndOnboardingCreatedDate(
                referAndReward.getMobileNumber());

        if (lkycEventData == null || lkycEventData.getFullKycDate() == null
                || lkycEventData.getOnboardingDate() == null)
            return;

        DateTimeFormatter formatter = new DateTimeFormatterBuilder().appendPattern(DateUtils.DEFAULT_FORMAT)
                .optionalStart().appendFraction(ChronoField.NANO_OF_SECOND, 1, 9, true).optionalEnd().toFormatter();

        LocalDateTime onBoardingCreatedOn = DateTimeUtils.convertDateToLocalDate(lkycEventData.getOnboardingDate().toString(), formatter);

        LocalDateTime fkyCreatedOn = DateTimeUtils.convertDateToLocalDate(lkycEventData.getFullKycDate().toString(), formatter);

        long fkycCompletedWithIn = ChronoUnit.MONTHS.between(onBoardingCreatedOn, fkyCreatedOn);

        String lkycCompletionMonthDuration = (String) referAndRewardFileMap.get("monthsAllowedForLkycCompletion");
        if (fkycCompletedWithIn <= Long.parseLong(lkycCompletionMonthDuration)) {
            //Send Event and user attribute to web engage//
            sendWebEngageEvent(Constants.TriggerCriteriaConstants.KYC_COMPLETION, rewardTransactionDetail);
        }
    }


    private String decryptAndVerifyResponse(String encryptedResponseBody) {

        String decryptedResponse = encryptDecryptUtil.decryption(encryptedResponseBody, propertiesConfig.getEncryptionDecryptionSecretKeyIv(), propertiesConfig.getEncryptionDecryptionSecretKey());

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Decrypted Response: {}",
                decryptedResponse);

        return decryptedResponse;
    }

    public AuthTokenResponse getAuthTokenForReferAndReward() {
        AuthTokenRequest authTokenRequest = AuthTokenRequest.builder()
                .clientId(propertiesConfig.getClientId())
                .clientSecret(propertiesConfig.getClientSecret())
                .grantType(propertiesConfig.getGrantType()).scope(propertiesConfig.getScope()).build();
        return callIntegrationApi(
                propertiesConfig.getReferAndRewardAuthTokenApiUrl(), authTokenRequest,
                AuthTokenResponse.class, false, false);
    }


    /**
     * Calls the integration API with the specified URL, request body, and handles authentication
     * headers.
     *
     * @param apiUrl                  The URL of the integration API.
     * @param requestBody             The request body to send.
     * @param responseClass           The expected response class type.
     * @param authTokenHeaderRequired Flag indicating whether to skip authentication header.
     * @param encryptedBody           Flag indicating whether the request body is encrypted.
     * @return The deserialized response object.
     * @throws ValidationException If there is an error or no data found in the response.
     */
    public <T> T callIntegrationApi(String apiUrl, Object requestBody, Class<T> responseClass,
            boolean authTokenHeaderRequired, boolean encryptedBody) {

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Calling integration API at: {}", apiUrl);

        try {

            HttpEntity<String> httpEntity = prepareHttpEntityForAPI(requestBody, authTokenHeaderRequired,
                    encryptedBody);

            LocalDateTime startTime = LocalDateTime.now();
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Calling vendor API at: {}, URL: {}", startTime, apiUrl);

            String response = restUtils.callRestApi(HttpMethod.POST, apiUrl, httpEntity.getHeaders(), httpEntity.getBody(), ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR);

            LocalDateTime endTime = LocalDateTime.now();
            Duration duration = Duration.between(startTime, endTime);

            loggerUtils.printLogStatement(LogLevelEnum.INFO,
                    "Vendor API responded at: {}, Duration: {} ms", endTime, duration.toMillis());

            if (encryptedBody) {
                response = decryptAndVerifyResponse(response);
            }

            return StringUtils.hasText(response) ? converter.convertJsonToObject(response, responseClass) : null;

        } catch (Exception exception) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.ERROR, "Encountered exception :: ", exception);
        }

        return null;
    }

    private HttpEntity<String> prepareHttpEntityForAPI(Object requestBody,
            boolean authTokenHeadersRequired, boolean encryptedBody) {

        HttpHeaders httpHeaders = new HttpHeaders();

        if (authTokenHeadersRequired) {
            AuthTokenResponse authTokenResponse = getAuthTokenForReferAndReward();
            httpHeaders.setBearerAuth(authTokenResponse.getAccessToken());
            httpHeaders.setContentType(MediaType.TEXT_PLAIN);
            httpHeaders.set("clientId", propertiesConfig.getClientId());
        } else {
            httpHeaders.setContentType(MediaType.APPLICATION_JSON);
        }

        if (encryptedBody) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Request body before encryption: {}, Headers: {}", gson.toJson(requestBody), httpHeaders);

            String encryptedRequestBody = encryptDecryptUtil.encryption(
                    converter.convertJsonToObject(Collections.singletonMap("apiBody", requestBody)),
                    propertiesConfig.getEncryptionDecryptionSecretKeyIv(),
                    propertiesConfig.getEncryptionDecryptionSecretKey());

            loggerUtils.printLogStatement(LogLevelEnum.INFO,
                    "Request body after encryption: {}, Headers: {}, requestBody: {}", encryptedRequestBody, httpHeaders,
                    requestBody);

            return new HttpEntity<>(encryptedRequestBody, httpHeaders);
        }

        String requestBodyAsJsonString = converter.convertJsonToObject(requestBody);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "requestBodyAsJsonString: {}, Headers: {}, Complete request: {}", requestBodyAsJsonString, httpHeaders, requestBody);

        return new HttpEntity<>(requestBodyAsJsonString, httpHeaders);
    }

    public void sendWebEngageEvent(String criteria, RewardTransactionDetail rewardTransactionDetail) {
        WebEngageEvent webEngageEvent = WebEngageEvent.builder().
                criteria(criteria)
                .mobileNumber(rewardTransactionDetail.getReward().getMobileNumber())
                .expiryDate(rewardTransactionDetail.getExpiryDate())
                .currency(rewardTransactionDetail.getCurrency())
                .rewardAmount(rewardTransactionDetail.getDenomination())
                .eventName(WebEngageEventsEnum.REWARD_EARNED.toString())
                .rewardType(rewardTransactionDetail.getRewardType())
                .createdOn(rewardTransactionDetail.getCreatedOn())
                .build();

        //Send Event and user attribute to web engage//
        rewardAsyncService.sendEventAndUserAttributeToWebEngage(webEngageEvent);
    }

    private RewardTransactionDetail getOrCreateRewardTransactionDetail(boolean alreadySaved, String requestId) {
        if (alreadySaved) {
            return rewardTransactionDetailRepository
                    .findByRequestId(requestId)
                    .orElseGet(RewardTransactionDetail::new);
        }
        return new RewardTransactionDetail();
    }

    private String handleCustomerRequest(CustomerReferAndRewardRequest customerRequest, RewardTransactionDetail rewardTransactionDetail) {
        rewardTransactionDetail.setCustomerName(customerRequest.getCustomerName());
        return customerRequest.getEventType();
    }

    private String handleTransactionRequest(CustomerTransactionRequest transactionRequest, RewardTransactionDetail rewardTransactionDetail) {

        rewardTransactionDetail.setTransactionAmount(
                BigDecimal.valueOf(transactionRequest.getTransactionAmount()));
        rewardTransactionDetail.setTransactionType(transactionRequest.getTransactionType());
        rewardTransactionDetail.setTransactionSubType(transactionRequest.getTransactionSubType());
        rewardTransactionDetail.setTransactionId(transactionRequest.getTransactionId());

        return transactionRequest.getEventType();
    }

    private String handleEventRequest(CustomerEventRequest eventRequest, RewardTransactionDetail rewardTransactionDetail) {

        rewardTransactionDetail.setActivityId(eventRequest.getActivityId());
        rewardTransactionDetail.setFipId(eventRequest.getFipId());
        rewardTransactionDetail.setAccountNumber(eventRequest.getAccountNumber());

        return eventRequest.getEventType();
    }

    private void updateRewardTransactionDetail(CommonReferAndRewardResponse commonReferAndRewardResponse, RewardTransactionDetail rewardTransactionDetail, boolean handleExceptionCase) {
        if (commonReferAndRewardResponse == null) {
            rewardTransactionDetail.setEligibleForRetry(handleExceptionCase);
            return;
        }
        Payload payload = commonReferAndRewardResponse.getPayload();

        if (payload != null && payload.getRewards() != null && !payload.getRewards().isEmpty()) {
            List<Reward> rewards = payload.getRewards();
            Optional<Reward> maxPointReward = rewards.stream().max(Comparator.comparing(Reward::getDenomination));
            if (maxPointReward.isPresent()) {
                Reward reward = maxPointReward.get();
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "Reward based on the point : {}", reward.getDenomination());
                rewardTransactionDetail.setDenomination(reward.getDenomination());
                rewardTransactionDetail.setAccrualDate(converter.convertRewardReferDate(reward.getAccrualDate()));
                rewardTransactionDetail.setExpiryDate(converter.convertRewardReferDate(reward.getExpiryDate()));
                rewardTransactionDetail.setPointStatus(reward.getPointStatus());
                rewardTransactionDetail.setOfferId(reward.getOfferId());
                rewardTransactionDetail.setRewardType(reward.getKind());
                rewardTransactionDetail.setCurrency(reward.getCurrency());
                rewardTransactionDetail.setCurrencyValue(reward.getDenomination());
            }
        }
        rewardTransactionDetail.setEligibleForRetry(false);
    }

    private RewardEventResponse getEligibilityResponse(String eventType, ReferAndReward referAndReward, String transactionType, double transactionAmount)
    {
        if (TpapRewardEnum.UPI_REGISTRATION.getValue().equalsIgnoreCase(eventType) || TpapRewardEnum.RUPAY_CC.getValue().equalsIgnoreCase(eventType)) {
            return rewardEligibilityService.checkTpapRewardEligibility(referAndReward, transactionType != null ? transactionType : "", transactionAmount);
        } else if (OnboardingRewardEnum.ALL_IN_ONE_ACCOUNT_OPEN.getValue().equalsIgnoreCase(eventType)) {
            return new RewardEventResponse(true, null, null);
        } else if(BankingRewardEnum.FD_CREATE.getValue().equalsIgnoreCase(eventType)) {
            return rewardEligibilityService.handleDepositEligibility(transactionAmount);
        }
        return null;
    }

    private ReferAndReward fetchReferAndRewardObject(String eventType, String mobileNumber, String requestType) {

        ReferAndReward referAndReward = referAndRewardRepository.findByEventTypeAndMobileNumber(eventType, mobileNumber).orElseGet(ReferAndReward::new);

        referAndReward.setMobileNumber(mobileNumber);
        referAndReward.setRequestType(requestType);
        referAndReward.setBalance(BigDecimal.ZERO);
        referAndReward.setEventType(eventType);

        return referAndReward;
    }

    private void addTransactionDetailList(String eventType, ReferAndReward referAndReward, RewardTransactionDetail rewardTransactionDetail)
    {
        if (!StringConstants.CUSTOMER_REGISTER.equalsIgnoreCase(eventType)) {
            List<RewardTransactionDetail> transactionDetailList = new ArrayList<>();
            transactionDetailList.add(rewardTransactionDetail);
            referAndReward.setTransactionDetailList(transactionDetailList);
            rewardTransactionDetail.setReward(referAndReward);
        }
    }

    private void handleRewardEligibilityForPayeeAddition(ReferAndReward referAndReward) {
        int countReward = rewardTransactionDetailRepository.countByReward(referAndReward);
        if (countReward == 1) {
            rewardEligibilityService.processAndUpdateIsReferAndRewardEligibleFofPayAddition(referAndReward, true);
        }
    }

    @Async("taskExecutor")
    public void processCustomerAsync(
            CustomerReferAndRewardRequest customerReferAndRewardRequest) {
        processCustomerRequest(customerReferAndRewardRequest);
    }


    public void sendEventAndUserAttributeToWebEngage(WebEngageEvent webEngageEvent) {
        rewardAsyncService.sendEventAndUserAttributeToWebEngage(webEngageEvent);
    }
}