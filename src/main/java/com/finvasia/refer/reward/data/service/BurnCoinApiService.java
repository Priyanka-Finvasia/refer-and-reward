package com.finvasia.refer.reward.data.service;

import static com.finvasia.refer.reward.data.constants.Constants.StringConstants.AMOUNT;
import static com.finvasia.refer.reward.data.constants.Constants.StringConstants.BURN_COIN_CONFIRM_ORDER_SUCCESS;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.BalanceApiRequest;
import com.finvasia.refer.reward.data.dto.BalanceApiResponse;
import com.finvasia.refer.reward.data.dto.BalanceCheckRequest;
import com.finvasia.refer.reward.data.dto.CheckBalanceDataResponse;
import com.finvasia.refer.reward.data.dto.CoinBurnRequest;
import com.finvasia.refer.reward.data.dto.ConfirmDataResponse;
import com.finvasia.refer.reward.data.dto.ConfirmOrderRequest;
import com.finvasia.refer.reward.data.dto.ConfirmOrderResponse;
import com.finvasia.refer.reward.data.dto.InitiateOrderRequest;
import com.finvasia.refer.reward.data.dto.InitiateOrderResponse;
import com.finvasia.refer.reward.data.dto.SsoTokenResponse;
import com.finvasia.refer.reward.data.enums.CoinTransactionType;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

@Service
public class BurnCoinApiService {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final Converter converter;
    private final RestUtils restUtils;
    private final EncryptDecryptUtil encryptDecryptUtil;
    private final RandomNumberUtility randomNumberUtility;
    private final ReferAndRewardRepository referAndRewardRepository;
    private final HmacSignatureService hmacSignatureService;

    public BurnCoinApiService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
                              Converter converter, RestUtils restUtils, EncryptDecryptUtil encryptDecryptUtil,
                              RandomNumberUtility randomNumberUtility, HmacSignatureService hmacSignatureService, ReferAndRewardRepository referAndRewardRepository) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.converter = converter;
        this.restUtils = restUtils;
        this.encryptDecryptUtil = encryptDecryptUtil;
        this.randomNumberUtility = randomNumberUtility;
        this.hmacSignatureService = hmacSignatureService;
        this.referAndRewardRepository = referAndRewardRepository;

    }

    public CheckBalanceDataResponse getBalanceCheck(BalanceCheckRequest balanceCheckRequest) {

        String clientId = propertiesConfig.getBurnApiClientId();
        String clientSecret = propertiesConfig.getBurnApiClientSecret();
        String clientKey = propertiesConfig.getBurnApiClientKey();
        String mobileNumber = balanceCheckRequest.getMobileNumber();

        try {

            SsoTokenResponse ssoTokenResponse = getToken(clientId, clientSecret, clientKey);

            String nonce = UUID.randomUUID().toString();

            long timestamp = Instant.now().getEpochSecond();

            BalanceApiRequest balanceRequest = BalanceApiRequest.builder().requestId(randomNumberUtility.getRandomNumberGenerate())
                    .customerUniqueIdentifier(mobileNumber).programCode(
                            propertiesConfig.getBurnCoinProgramCode())
                    .customerIdentificationMethod(propertiesConfig.getBurnCoinCustomerIdentificationMethod())
                    .invoiceAmt(AMOUNT).build();

            String requestBody = converter.convertJsonToObject(balanceRequest);

            String burnCoinBalanceApiUrl = propertiesConfig.getBurnCoinBalanceApiUrl();

            String signAuthBalance = hmacSignatureService.generateHmacSignature(
                    StringConstants.HTTP_METHOD, nonce, timestamp, burnCoinBalanceApiUrl, requestBody, clientId, clientSecret, clientKey
            );

            BalanceApiResponse balanceApiResponse = (BalanceApiResponse) callIntegrationApi(
                    signAuthBalance, ssoTokenResponse.getData().getAccessToken(), requestBody,
                    burnCoinBalanceApiUrl, BalanceApiResponse.class);

            if (balanceApiResponse != null && balanceApiResponse.isSuccess()) {
                String responseCode = String.valueOf(balanceApiResponse.getCode());
                if (StringConstants.HTTP_SUCCESS.equals(responseCode)) {
                    loggerUtils.printLogStatement(LogLevelEnum.INFO,
                            "SUCCESS response received for mobileNumber={}, response={}", mobileNumber, balanceApiResponse);
                    return balanceApiResponse.getData();
                } else {
                    loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                            "Failed to get balance: mobileNumber={}, reason={}", mobileNumber, balanceApiResponse.getMessage());
                }
            }

            throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
        } catch (Exception e) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.ERROR,
                    "ERROR: getBalanceCheck() : unable to call refer and reward get balance api in method getBalanceCheck due to {}", e);
            throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
        }
    }

    public String initiateAndConfirmOrder(CoinBurnRequest coinBurnRequest) {

        String clientId = propertiesConfig.getBurnApiClientId();
        String clientSecret = propertiesConfig.getBurnApiClientSecret();
        String clientKey = propertiesConfig.getBurnApiClientKey();
        String mobileNumber = coinBurnRequest.getMobileNumber();

        try {

            SsoTokenResponse ssoTokenResponse = getToken(clientId, clientSecret, clientKey);

            String nonceBalance = UUID.randomUUID().toString();

            long timestampBalance = Instant.now().getEpochSecond();

            InitiateOrderRequest initiateOrderRequest = createInitiateOrderRequest(
                    randomNumberUtility.getRandomNumberGenerate(), coinBurnRequest);

            String requestBody = converter.convertJsonToObject(initiateOrderRequest);

            String token = ssoTokenResponse.getData().getAccessToken();

            String burnCoinInitiateOrderApiUrl = propertiesConfig.getBurnCoinInitiateOrderApiUrl();

            String signAuthBalance = hmacSignatureService.generateHmacSignature(
                    StringConstants.HTTP_METHOD, nonceBalance, timestampBalance, burnCoinInitiateOrderApiUrl, requestBody, clientId, clientSecret, clientKey
            );

            InitiateOrderResponse initiateOrderResponse = (InitiateOrderResponse) callIntegrationApi(signAuthBalance, token, requestBody,
                    propertiesConfig.getBurnCoinInitiateOrderApiUrl(), InitiateOrderResponse.class);

            if (initiateOrderResponse != null && initiateOrderResponse.isSuccess()) {
                String responseCode = String.valueOf(initiateOrderResponse.getCode());
                if (StringConstants.HTTP_SUCCESS.equals(responseCode)) {
                    String epayId = initiateOrderResponse.getData().getEpayId();
                    loggerUtils.printLogStatement(LogLevelEnum.INFO,
                            "SUCCESS response received for mobileNumber={}, response={}", mobileNumber, initiateOrderResponse);
                    ConfirmDataResponse confirmDataResponse = confirmOrder(mobileNumber, epayId, token, clientId, clientSecret, clientKey);
                    if (confirmDataResponse != null) {
                        ReferAndReward referAndReward = new ReferAndReward();
                        referAndReward.setEventType(Constants.StringConstants.GAMING);
                        referAndReward.setRequestType(Constants.StringConstants.TRANSACTION_PROCESS);
                        referAndReward.setMobileNumber(mobileNumber);

                        loggerUtils.printLogStatement(LogLevelEnum.INFO,"Reward is successfully save ::  {} ", mobileNumber);

                        RewardTransactionDetail rewardTransactionDetail = new RewardTransactionDetail();
                        rewardTransactionDetail.setActivityId(epayId);
                        rewardTransactionDetail.setRequestId(initiateOrderRequest.getRequestId());

                        rewardTransactionDetail.setTransactionType(Constants.StringConstants.GAMING);
                        rewardTransactionDetail.setTransactionSubType(CoinTransactionType.BURN.getValue());
                        rewardTransactionDetail.setTransactionAmount(new BigDecimal(coinBurnRequest.getAmount()));

                        rewardTransactionDetail.setReward(referAndReward);

                        rewardTransactionDetail.setTransactionId(epayId);

                        List<RewardTransactionDetail>  rewardTransactionDetailList = new ArrayList<>();

                        rewardTransactionDetailList.add(rewardTransactionDetail);

                        referAndReward.setTransactionDetailList(rewardTransactionDetailList);

                        referAndRewardRepository.save(referAndReward);

                        loggerUtils.printLogStatement(LogLevelEnum.INFO,"rewardTransactionDetail is successfully save ::  {} ", mobileNumber);
                    }
                    return BURN_COIN_CONFIRM_ORDER_SUCCESS;
                } else {
                    loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                            "Failed to initiate order for mobileNumber={}, reason={}", mobileNumber, initiateOrderResponse.getMessage());
                }
            }

            throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
        } catch (Exception e) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.ERROR,
                    "ERROR: initiateAndConfirmOrder() :: unable to call refer and reward burn coin api in method initiateAndConfirmOrder due to {}", e);
            throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
        }
    }

    public ConfirmDataResponse confirmOrder(String mobileNumber, String epayId, String token, String clientId, String clientSecret, String clientKey) {

        String nonceBalance = UUID.randomUUID().toString();
        long timestampBalance = Instant.now().getEpochSecond();
        ConfirmOrderRequest confirmOrderRequest = ConfirmOrderRequest.builder().otp(propertiesConfig.getBurnCoinOtp()).epayId(epayId).build();
        String burnCoinConfirmOrderApiUrl = propertiesConfig.getBurnCoinConfirmOrderApiUrl();
        String requestBody = converter.convertJsonToObject(confirmOrderRequest);

        String signAuthBalance = hmacSignatureService.generateHmacSignature(
                StringConstants.HTTP_METHOD, nonceBalance, timestampBalance, burnCoinConfirmOrderApiUrl, requestBody, clientId, clientSecret, clientKey
        );

        ConfirmOrderResponse confirmOrderResponse = (ConfirmOrderResponse) callIntegrationApi(signAuthBalance, token, requestBody, burnCoinConfirmOrderApiUrl, ConfirmOrderResponse.class);

        if (confirmOrderResponse != null && confirmOrderResponse.isSuccess()) {
            return confirmOrderResponse.getData();
        } else {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                    "Failed to confirm order for mobileNumber={}, reason={}", mobileNumber, confirmOrderResponse);
        }
        throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
    }

    public SsoTokenResponse getToken(String clientId, String clientSecret, String clientKey) {

        String nonce = UUID.randomUUID().toString();

        long timestamp = Instant.now().getEpochSecond();

        String requestUri = propertiesConfig.getSsoAccessTokenApiUrl();

        String signAuth = hmacSignatureService.generateHmacSignature(
                StringConstants.HTTP_METHOD, nonce, timestamp, requestUri, StringConstants.PAYLOAD, clientId, clientSecret, clientKey
        );

        return (SsoTokenResponse) callTokenIntegrationApi(
                nonce, timestamp, requestUri, StringConstants.PAYLOAD, signAuth,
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
                        ReferAndRewardDataServiceErrorMessageCodeEnum.REFER_API_INVALID_RESPONSE);
            }

            String decryptedResponse = encryptDecryptUtil.decryptAESGCM(
                    responseBody, propertiesConfig.getBurnApiEncryptionKey().getBytes());

            String createdSignAuth = hmacSignatureService.generateHmacSignature(
                    StringConstants.HTTP_SUCCESS, nonce, unixTimestamp, apiUrl, decryptedResponse, propertiesConfig.getBurnApiClientId(), propertiesConfig.getBurnApiClientSecret(), propertiesConfig.getBurnApiClientKey()
            );

            List<String> receivedSignAuthHeader = responseEntity.getHeaders()
                    .get(StringConstants.SIGN_AUTH);
            if (!CollectionUtils.isEmpty(receivedSignAuthHeader)) {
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
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                    "Error calling integration API at: {}. Status code: {}", apiUrl,
                    responseEntity.getStatusCode());
            throw new ValidationException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
        }
    }

    private HttpEntity<String> prepareHttpEntityForTokenAPI(String requestBody, String signAuth,
                                                            String ssoSignAuthToken) {

        HttpHeaders headers = new HttpHeaders();
        headers.set(StringConstants.CLIENT_ID, propertiesConfig.getBurnApiClientId());
        headers.set(StringConstants.SIGN_AUTH, signAuth);

        if (ssoSignAuthToken != null) {
            headers.add(HttpHeaders.AUTHORIZATION, "Bearer " + ssoSignAuthToken);
            headers.set(StringConstants.SUB_CLIENT_ID, propertiesConfig.getBurnApiSubClientId());
        }
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> httpEntity = new HttpEntity<>(requestBody, headers);

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "Prepared HttpEntity for API call: {}",
                httpEntity);

        return httpEntity;
    }

    private InitiateOrderRequest createInitiateOrderRequest(String requestId,
                                                            CoinBurnRequest coinBurnRequest) {
        return InitiateOrderRequest.builder().requestId(requestId)
                .customerUniqueIdentifier(coinBurnRequest.getMobileNumber()).programCode(
                        propertiesConfig.getBurnCoinProgramCode())
                .customerIdentificationMethod(propertiesConfig.getBurnCoinCustomerIdentificationMethod())
                .orderNo(requestId)
                .invoiceAmt(Double.parseDouble(coinBurnRequest.getAmount())).build();
    }


    private void validateResponse(int code, String message, boolean success) {
        if (code != 200 || !success) {
            throw new ValidationException(message);
        }
    }

    public Object callIntegrationApi(String signAuthBalance, String token, String json, String apiUrl, Class<?> responseClass) {
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Calling integration API for url {} with request body {}", apiUrl, json);

        try {
            byte[] key = propertiesConfig.getBurnApiEncryptionKey().getBytes(StandardCharsets.UTF_8); // 32-byte key

            String encryptedBody = encryptDecryptUtil.encryptAESGCM(json,key);

            HttpEntity<String> httpEntity = prepareHttpEntityForTokenAPI(encryptedBody, signAuthBalance, token);

            ResponseEntity<String> responseEntity = restUtils.callRestApiGetResponseEntity(
                    HttpMethod.POST, apiUrl, httpEntity.getHeaders(), httpEntity.getBody(),
                    ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR
            );

            if (responseEntity.getStatusCode().is2xxSuccessful()) {

                String responseBody = responseEntity.getBody();

                if (responseBody == null) {
                    throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
                }

                return handleDecryptedResponse(responseBody, responseClass);
            } else {

                loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                        "ERROR: calling integration API at: {}. Error details: {}", responseEntity);
                throw new ValidationException(
                        ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
            }

        } catch (Exception e) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.ERROR,
                    "ERROR: unable to call refer and reward due to {}", e);
            throw new ValidationException( ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
        }

    }

    private Object handleDecryptedResponse(String responseBody, Class<?> responseClass) {

        String decryptedResponse = encryptDecryptUtil.decryptAESGCM(responseBody,
                propertiesConfig.getBurnApiEncryptionKey().getBytes());

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Decrypted Response: {}",
                decryptedResponse);

        if (decryptedResponse == null) {
            throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
        }

        Object parsedResponse = converter.convertJsonToObject(decryptedResponse, responseClass);

        if (parsedResponse == null) {
            throw new ValidationException("Failed to parse decrypted API response");
        }

        if (parsedResponse instanceof BalanceApiResponse balanceResponse) {
            validateResponse(balanceResponse.getCode(), balanceResponse.getMessage(), balanceResponse.isSuccess());
            return balanceResponse;
        }

        if (parsedResponse instanceof InitiateOrderResponse orderResponse) {
            validateResponse(orderResponse.getCode(), orderResponse.getMessage(), orderResponse.isSuccess());
            return orderResponse;
        }

        return parsedResponse;
    }

}
