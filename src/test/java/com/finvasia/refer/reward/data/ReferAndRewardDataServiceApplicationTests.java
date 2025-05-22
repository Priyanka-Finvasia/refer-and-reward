/*
package com.finvasia.refer.reward.data;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ExpectationFailedException;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.AwsSecretManagerUtil;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.nbauth.service.AuthUserService;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.config.StaticConfig;
import com.finvasia.refer.reward.data.dto.AuthTokenRequest;
import com.finvasia.refer.reward.data.dto.CommonReferAndRewardResponse;
import com.finvasia.refer.reward.data.dto.CustomerEventRequest;
import com.finvasia.refer.reward.data.dto.CustomerProfileRequest;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.dto.CustomerTransactionRequest;
import com.finvasia.refer.reward.data.dto.TransactionRequest;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.mockObjects.MockReferAndRewardEntity;
import com.finvasia.refer.reward.data.mockObjects.ReferAndRewardMockResponse;
import com.finvasia.refer.reward.data.mockObjects.ReferAndRewardRequestMock;
import com.finvasia.refer.reward.data.model.EventRequest;
import com.finvasia.refer.reward.data.service.ReferAndRewardDataService;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import com.finvasia.refer.reward.data.util.WebEngageEventUtils;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cloud.autoconfigure.RefreshAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;

import java.util.Collections;

import static org.hibernate.validator.internal.util.Contracts.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SpringBootTest
@ImportAutoConfiguration(RefreshAutoConfiguration.class)
@ContextConfiguration(classes = {PropertiesConfig.class, ObjectMapper.class,
        ReferAndRewardDataServiceApplicationTests.TestConfig.class})
@TestPropertySource(properties = {"nb.logging.level=DEBUG",
        "refer.and.reward.auth.token.api.url=localhost:9001/api/",
        "refer.and.reward.process.customer.api.url=localhost:9001/api/",
        "refer.and.reward.process.transaction.api.url=localhost:9001/api/",
        "refer.and.reward.process.event.api.url=localhost:9001/api/", "fv.timestamp.buffer.count=6000"})
class ReferAndRewardDataServiceApplicationTests {

    @Mock
    private AwsSecretManagerUtil awsSecretManagerUtil;
    @Mock
    private SecretsManagerClient secretsManagerClient;
    @Mock
    private AuthUserService authUserService;
    @Mock
    private RestUtils restUtils;
    @Mock
    private LogLevelEnum logLevelEnum;
    @Mock
    private RandomNumberUtility randomNumberUtility;
    @Mock
    private ReferAndRewardRepository referAndRewardRepository;
    private EncryptDecryptUtil encryptDecryptUtil;
    @Autowired
    private PropertiesConfig propertiesConfig;
    @InjectMocks
    private ReferAndRewardDataService referAndRewardDataService;
    private ReferAndRewardMockResponse referAndRewardMockResponse;
    private ReferAndRewardRequestMock referAndRewardRequestMock;
    private MockReferAndRewardEntity mockReferAndRewardEntity;
    private Gson gson;
    private ObjectMapper objectMapper;
    @Mock
    private LoggerUtils loggerUtils;
    private Converter converter;

    private StaticConfig staticConfig;

    private static final String VALID_REFER_REWARD_ID = "123";
    private static final String INVALID_REFER_REWARD_ID = "0";
    private static final String RESPONSE_SUCCESS = "Success";
    @Mock
    private DateTimeUtils referAndRewardDateTimeUtils;
    private WebEngageEventUtils webEngageEventUtils;
    @BeforeEach
    void init() {
        referAndRewardRequestMock = new ReferAndRewardRequestMock();
        referAndRewardMockResponse = new ReferAndRewardMockResponse();
        mockReferAndRewardEntity = new MockReferAndRewardEntity();
        staticConfig = new StaticConfig();

        objectMapper = new ObjectMapper();
        converter = new Converter(objectMapper, loggerUtils, propertiesConfig, gson);
        encryptDecryptUtil = new EncryptDecryptUtil(loggerUtils, propertiesConfig);
        referAndRewardDataService = new ReferAndRewardDataService(loggerUtils, propertiesConfig,
                converter, gson, restUtils, encryptDecryptUtil, referAndRewardRepository,
                randomNumberUtility, staticConfig,referAndRewardDateTimeUtils, webEngageEventUtils);
        ReflectionTestUtils.setField(referAndRewardDataService, "propertiesConfig",
                propertiesConfig);
        ReflectionTestUtils.setField(referAndRewardDataService, "restUtils", restUtils);
        ReflectionTestUtils.setField(propertiesConfig, "clientId", "123***");
        ReflectionTestUtils.setField(propertiesConfig, "clientSecret", "123***");
        ReflectionTestUtils.setField(propertiesConfig, "scope", "123***");
        ReflectionTestUtils.setField(propertiesConfig, "grantType", "123***");

        ReflectionTestUtils.setField(propertiesConfig, "encryptionDecryptionSecretKey",
                "BnDyrnTBR5tpxwAR2t1qWMhO5SDgJXp7");
        ReflectionTestUtils.setField(propertiesConfig, "encryptionDecryptionSecretKeyIv",
                "SHOONYA");

        gson = new GsonBuilder().serializeNulls().create();
        ReflectionTestUtils.setField(referAndRewardDataService, "gson", gson);
    }

    @TestConfiguration
    static class TestConfig {

        @Bean
        public SecretsManagerClient secretsManagerClient() {
            return mock(SecretsManagerClient.class);
        }

        @Bean
        public AwsSecretManagerUtil awsSecretManagerUtil() {
            return mock(AwsSecretManagerUtil.class);
        }
    }

    @Test
    void processCustomerRequest() throws JsonProcessingException {

        CustomerReferAndRewardRequest customerReferAndRewardRequest = referAndRewardRequestMock.getCustomerReferAndRewardRequest();
        CommonReferAndRewardResponse commonReferAndRewardResponse = referAndRewardMockResponse.getCommonReferAndRewardResponseForCustomerProcess();
        CustomerProfileRequest customerProfileRequest = referAndRewardRequestMock.getCustomerProfileRequest();
        setMockReferAndRewardEntityAsEmpty();

        authToken();

        customerProfileRequest.setRegistrationDate(converter.currentDate());

        HttpMethod httpMethod = HttpMethod.POST;
        HttpHeaders apiHeaders = new HttpHeaders();
        apiHeaders.setBearerAuth(
                referAndRewardMockResponse.getAuthTokenResponse().getAccessToken());
        apiHeaders.setContentType(MediaType.TEXT_PLAIN);
        apiHeaders.set("clientId", propertiesConfig.getClientId());

        String requestBody = encryptDecryptUtil.encryption(converter.convertJsonToObject(
                        Collections.singletonMap("apiBody", customerProfileRequest)),
                propertiesConfig.getEncryptionDecryptionSecretKeyIv(),
                propertiesConfig.getEncryptionDecryptionSecretKey());
        String responseBody = encryptDecryptUtil.encryption(
                gson.toJson(commonReferAndRewardResponse),
                propertiesConfig.getEncryptionDecryptionSecretKeyIv(),
                propertiesConfig.getEncryptionDecryptionSecretKey());

        HttpEntity httpEntity = new HttpEntity<>(requestBody, apiHeaders);
        String apiUrl = propertiesConfig.getReferAndRewardProcessCustomerApiUrl();
        ResponseEntity<String> responseEntity = ResponseEntity.ok().body(responseBody);

        when(restUtils.callRestApiGetResponseEntity(httpMethod, apiUrl, httpEntity.getHeaders(),
                httpEntity.getBody(),
                ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR)).thenReturn(
                responseEntity);

        referAndRewardDataService.processCustomerRequest(customerReferAndRewardRequest);
        assertEquals(commonReferAndRewardResponse, gson.fromJson(
                        encryptDecryptUtil.decryption(responseEntity.getBody(),
                                propertiesConfig.getEncryptionDecryptionSecretKeyIv(),
                                propertiesConfig.getEncryptionDecryptionSecretKey()),
                        CommonReferAndRewardResponse.class),
                "The response body should match the expected refer and reward response");


    }

    @Test
    void processTransactionRequest() throws JsonProcessingException {
        CustomerTransactionRequest customerTransactionRequest = referAndRewardRequestMock.getCustomerTransactionRequest();
        CommonReferAndRewardResponse commonReferAndRewardResponse = referAndRewardMockResponse.getCommonReferAndRewardResponseForCustomerProcess();
        TransactionRequest transactionRequest = referAndRewardRequestMock.getTransactionRequest();
        when(randomNumberUtility.getRandomNumberGenerate()).thenReturn("3ea3238616987186");

        authToken();

        transactionRequest.setTransactionDate(converter.currentDate());

        HttpMethod httpMethod = HttpMethod.POST;
        HttpHeaders apiHeaders = new HttpHeaders();
        apiHeaders.setBearerAuth(
                referAndRewardMockResponse.getAuthTokenResponse().getAccessToken());
        apiHeaders.setContentType(MediaType.TEXT_PLAIN);
        apiHeaders.set("clientId", propertiesConfig.getClientId());

        String requestBody = encryptDecryptUtil.encryption(
                converter.convertJsonToObject(Collections.singletonMap("apiBody", transactionRequest)),
                propertiesConfig.getEncryptionDecryptionSecretKeyIv(),
                propertiesConfig.getEncryptionDecryptionSecretKey());
        String responseBody = encryptDecryptUtil.encryption(
                gson.toJson(commonReferAndRewardResponse),
                propertiesConfig.getEncryptionDecryptionSecretKeyIv(),
                propertiesConfig.getEncryptionDecryptionSecretKey());

        HttpEntity httpEntity = new HttpEntity<>(requestBody, apiHeaders);
        String apiUrl = propertiesConfig.getReferAndRewardProcessTransactionApiUrl();
        ResponseEntity<String> responseEntity = ResponseEntity.ok().body(responseBody);

        when(restUtils.callRestApiGetResponseEntity(httpMethod, apiUrl, httpEntity.getHeaders(),
                httpEntity.getBody(),
                ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR)).thenReturn(
                responseEntity);
        referAndRewardDataService.processTransactionRequest(customerTransactionRequest);
        assertNotNull(transactionRequest.getTransactionDate(), "Transaction date should not be null");

    }

    @Test
    void processEventRequest() throws JsonProcessingException {
        CustomerEventRequest customerEventRequest = referAndRewardRequestMock.getCustomerEventRequest();
        CommonReferAndRewardResponse commonReferAndRewardResponse = referAndRewardMockResponse.getCommonReferAndRewardResponseForCustomerProcess();
        EventRequest eventRequest = referAndRewardRequestMock.getEventrequest();
        setMockReferAndRewardEntityAsEmpty();

        authToken();

        eventRequest.setActivityDate(converter.currentDate());

        HttpMethod httpMethod = HttpMethod.POST;
        HttpHeaders apiHeaders = new HttpHeaders();
        apiHeaders.setBearerAuth(
                referAndRewardMockResponse.getAuthTokenResponse().getAccessToken());
        apiHeaders.setContentType(MediaType.TEXT_PLAIN);
        apiHeaders.set("clientId", propertiesConfig.getClientId());

        String requestBody = encryptDecryptUtil.encryption(
                converter.convertJsonToObject(Collections.singletonMap("apiBody", eventRequest)),
                propertiesConfig.getEncryptionDecryptionSecretKeyIv(),
                propertiesConfig.getEncryptionDecryptionSecretKey());
        String responseBody = encryptDecryptUtil.encryption(
                gson.toJson(commonReferAndRewardResponse),
                propertiesConfig.getEncryptionDecryptionSecretKeyIv(),
                propertiesConfig.getEncryptionDecryptionSecretKey());

        HttpEntity httpEntity = new HttpEntity<>(requestBody, apiHeaders);
        String apiUrl = propertiesConfig.getReferAndRewardProcessEventApiUrl();
        ResponseEntity<String> responseEntity = ResponseEntity.ok().body(responseBody);

        when(restUtils.callRestApiGetResponseEntity(httpMethod, apiUrl, httpEntity.getHeaders(),
                httpEntity.getBody(),
                ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR)).thenReturn(
                responseEntity);
        referAndRewardDataService.processEventRequest(customerEventRequest);
        assertNotNull(eventRequest.getActivityDate(), "Activity date should not be null");

    }

    private void setMockReferAndRewardEntityAsEmpty() {
        when(referAndRewardRepository.findByEventTypeAndMobileNumber(anyString(),
                anyString())).thenReturn(mockReferAndRewardEntity.getReferAndRewardWithData());
        when(randomNumberUtility.getRandomNumberGenerate()).thenReturn("3ea3238616987186");
    }

    private void setMockReferAndRewardEntityAsData() {
        when(referAndRewardRepository.findByEventTypeAndMobileNumber(anyString(),
                anyString())).thenReturn(mockReferAndRewardEntity.getReferAndReward());
    }

    private void authToken() throws JsonProcessingException {
        HttpMethod httpMethod = HttpMethod.POST;
        HttpHeaders apiHeaders = new HttpHeaders();
        apiHeaders.setContentType(MediaType.APPLICATION_JSON);
        AuthTokenRequest authTokenRequest = referAndRewardRequestMock.getAuthTokenRequest();
        HttpEntity httpEntity = new HttpEntity<>(gson.toJson(authTokenRequest), apiHeaders);
        String apiUrl = propertiesConfig.getReferAndRewardAuthTokenApiUrl();
        ResponseEntity<String> responseEntity = ResponseEntity.ok().body(
                new ObjectMapper().writeValueAsString(
                        referAndRewardMockResponse.getAuthTokenResponse()));
        when(restUtils.callRestApiGetResponseEntity(httpMethod, apiUrl, httpEntity.getHeaders(),
                httpEntity.getBody(),
                ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR)).thenReturn(
                responseEntity);
    }


    @Test
    void testReferAndRewardAlreadyProcessed() {

        CustomerReferAndRewardRequest customerReferAndRewardRequest = new CustomerReferAndRewardRequest();
        customerReferAndRewardRequest.setEventType("");
        customerReferAndRewardRequest.setMobileNumber("");
        setMockReferAndRewardEntityAsData();
        ExpectationFailedException thrown = assertThrows(ExpectationFailedException.class, () -> {
            referAndRewardDataService.processCustomerRequest(customerReferAndRewardRequest);
        });

        assertEquals(
                ReferAndRewardDataServiceErrorMessageCodeEnum.ALREADY_PROCESSED_CUSTOMER.getCode(),
                thrown.getErrorCode());
    }

    @Test
    @DisplayName("referAndRewardDataService_getUnlockRewards_success")
    void dashbardService_getUnlockRewards_success() {
        ReferAndReward referAndReward = referAndRewardRequestMock.getMockEntity();
        when(referAndRewardRepository.findById(Long.valueOf(VALID_REFER_REWARD_ID)))
            .thenReturn(Optional.of(referAndReward));
        int result = referAndRewardDataService.unlockRewards(VALID_REFER_REWARD_ID);

        assertEquals(0, result);
        assertEquals(false, referAndReward.isUnlockRewardStatus());
    }

    @Test
    @DisplayName("referAndRewardDataService_getUnlockRewards_noDataFound")
    void dashbardService_getUnlockRewards_noDataFound() {
        Optional<ReferAndReward> referAndReward = Optional.empty();
        when(referAndRewardRepository.findById(Long.valueOf(INVALID_REFER_REWARD_ID)))
            .thenReturn(referAndReward);

        ValidationException exception = assertThrows(ValidationException.class,
            () -> referAndRewardDataService.unlockRewards(INVALID_REFER_REWARD_ID));

        assertEquals(ReferAndRewardDataServiceErrorMessageCodeEnum.NO_REWARD_FOUND.getMessage(), exception.getMessage());
        verify(referAndRewardRepository, never()).save(ArgumentMatchers.any());
    }

}
*/
