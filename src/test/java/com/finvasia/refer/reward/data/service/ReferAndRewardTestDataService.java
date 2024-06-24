package com.finvasia.refer.reward.data.service;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.AwsSecretManagerUtil;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.nbauth.service.AuthUserService;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.dto.AuthTokenRequest;
import com.finvasia.refer.reward.data.dto.CommonReferAndRewardResponse;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.mockObjects.MockReferAndRewardEntity;
import com.finvasia.refer.reward.data.mockObjects.ReferAndRewardMockResponse;
import com.finvasia.refer.reward.data.mockObjects.ReferAndRewardRequestMock;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.cloud.autoconfigure.RefreshAutoConfiguration;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;

@ExtendWith(MockitoExtension.class)
@SpringBootTest
@ImportAutoConfiguration(RefreshAutoConfiguration.class)
@ContextConfiguration(classes = {PropertiesConfig.class, ObjectMapper.class,
    AwsSecretManagerUtil.class,
    SecretsManagerClient.class})
@TestPropertySource(properties = {"nb.logging.level=DEBUG",
    "refer.and.reward.auth.token.api.url=localhost:9001/api/",
    "refer.and.reward.process.customer.api.url=localhost:9001/api/",
    "refer.and.reward.process.transaction.api.url=localhost:9001/api/",
    "refer.and.reward.process.event.api.url=localhost:9001/api/",
    "fv.timestamp.buffer.count=6000"
})
public class ReferAndRewardTestDataService {

    @MockBean
    private AwsSecretManagerUtil awsSecretManagerUtil;
    @MockBean
    private SecretsManagerClient secretsManagerClient;
    @Mock
    private AuthUserService authUserService;
    @Mock
    private RestUtils restUtils;
    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private LoggerUtils loggerUtils;
    @Mock
    private Converter converter;
    @Mock
    private RandomNumberUtility randomNumberUtility;
    @Mock
    private ReferAndRewardRepository referAndRewardRepository;
    @Mock
    private EncryptDecryptUtil encryptDecryptUtil;
    @Autowired
    private PropertiesConfig propertiesConfig;
    @InjectMocks
    private ReferAndRewardDataService referAndRewardDataService;
    private ReferAndRewardMockResponse referAndRewardMockResponse;

    private ReferAndRewardRequestMock referAndRewardRequestMock;

    private MockReferAndRewardEntity mockReferAndRewardEntity;

    private Gson gson;

    @BeforeEach
    void init() {
        referAndRewardRequestMock = new ReferAndRewardRequestMock();
        referAndRewardMockResponse = new ReferAndRewardMockResponse();
        mockReferAndRewardEntity = new MockReferAndRewardEntity();
        converter = new Converter(objectMapper, loggerUtils);
        ReflectionTestUtils.setField(referAndRewardDataService, "propertiesConfig",
            propertiesConfig);
        ReflectionTestUtils.setField(referAndRewardDataService, "converter", converter);
        ReflectionTestUtils.setField(referAndRewardDataService, "restUtils", restUtils);
        ReflectionTestUtils.setField(propertiesConfig, "clientId", "123***");
        ReflectionTestUtils.setField(propertiesConfig, "encryptionDecryptionSecretKeyIv",
            "cadf900a157437ed29f3aa930fdf****");
        ReflectionTestUtils.setField(propertiesConfig, "encryptionDecryptionSecretKey",
            "97ff4b405d44****");
        ReflectionTestUtils.setField(propertiesConfig, "clientSecret", "123***");
        ReflectionTestUtils.setField(propertiesConfig, "scope", "123***");
        ReflectionTestUtils.setField(propertiesConfig, "grantType", "123***");
        gson = new GsonBuilder().serializeNulls().create();
        ReflectionTestUtils.setField(referAndRewardDataService, "gson", gson);
    }

    @Test
    void processCustomerRequest() throws JsonProcessingException {

        CustomerReferAndRewardRequest customerReferAndRewardRequest = referAndRewardRequestMock.getCustomerReferAndRewardRequest();
        CommonReferAndRewardResponse commonReferAndRewardResponse = referAndRewardMockResponse.getCommonReferAndRewardResponseForCustomerProcess();

        setMockReferAndRewardEntityAsEmpty();

        authToken();

        HttpMethod httpMethod = HttpMethod.POST;
        HttpHeaders apiHeaders = new HttpHeaders();
        apiHeaders.setBearerAuth(
            referAndRewardMockResponse.getAuthTokenResponse().getAccessToken());
        apiHeaders.setContentType(MediaType.TEXT_PLAIN);
        apiHeaders.set("clientId", propertiesConfig.getClientId());
        HttpEntity httpEntity = new HttpEntity<>(customerReferAndRewardRequest, apiHeaders);
        String apiUrl = propertiesConfig.getReferAndRewardAuthTokenApiUrl();
        ResponseEntity<String> responseEntity = ResponseEntity.ok()
            .body(gson.toJson(commonReferAndRewardResponse));

        when(restUtils.callRestApiGetResponseEntity(httpMethod, apiUrl, httpEntity.getHeaders(),
            httpEntity.getBody(),
            ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR)
        ).thenReturn(responseEntity);

        referAndRewardDataService.processCustomerRequest(customerReferAndRewardRequest);
    }

    @Test
    void processTransactionRequest() {

    }

    @Test
    void processEventRequest() {

    }

    private void setMockReferAndRewardEntityAsEmpty() {
        when(referAndRewardRepository.findByEventTypeAndMobileNumber(anyString(),
            anyString())).thenReturn(
            mockReferAndRewardEntity.getReferAndReward());
        // Stubbing generateHexKey() method to always return the same value
        when(randomNumberUtility.getRandomNumberGenerate()).thenReturn("3ea3238616987186");
    }

    private void setMockReferAndRewardEntityAsData() {
        when(referAndRewardRepository.findByEventTypeAndMobileNumber(anyString(),
            anyString())).thenReturn(
            mockReferAndRewardEntity.getReferAndRewardWithData());
    }

    private void authToken() throws JsonProcessingException {
        HttpMethod httpMethod = HttpMethod.POST;
        HttpHeaders apiHeaders = new HttpHeaders();
        apiHeaders.setContentType(MediaType.APPLICATION_JSON);
        AuthTokenRequest authTokenRequest = referAndRewardRequestMock.getAuthTokenRequest();
        HttpEntity httpEntity = new HttpEntity<>(gson.toJson(authTokenRequest), apiHeaders);
        String apiUrl = propertiesConfig.getReferAndRewardAuthTokenApiUrl();
        ResponseEntity<String> responseEntity = ResponseEntity.ok()
            .body(new ObjectMapper().writeValueAsString(referAndRewardMockResponse.getAuthTokenResponse()));
        when(restUtils.callRestApiGetResponseEntity(httpMethod, apiUrl, httpEntity.getHeaders(),
            httpEntity.getBody(),
            ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR)
        ).thenReturn(responseEntity);
    }

}
