package com.finvasia.refer.reward.data.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.model.games.BalanceApiResponse;
import com.finvasia.refer.reward.data.model.games.BalanceCheckRequest;
import com.finvasia.refer.reward.data.model.games.CheckBalanceDataResponse;
import com.finvasia.refer.reward.data.model.games.CoinBurnRequest;
import com.finvasia.refer.reward.data.dto.ConfirmOrderRequest;
import com.finvasia.refer.reward.data.dto.ConfirmOrderResponse;
import com.finvasia.refer.reward.data.dto.InitiateOrderResponse;
import com.finvasia.refer.reward.data.dto.SsoTokenResponse;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.mockObjects.MockBurnCoinApiRequest;
import com.finvasia.refer.reward.data.mockObjects.MockBurnCoinApiResponse;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import com.google.gson.Gson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

class BurnCoinApiServiceTest {

    @Mock
    private LoggerUtils loggerUtils;

    @Mock
    private PropertiesConfig propertiesConfig;

    private Converter converter;

    @Mock
    private RestUtils restUtils;

    @Mock
    private EncryptDecryptUtil encryptDecryptUtil;
    @Mock
    private RandomNumberUtility randomNumberUtility;
    @Mock
    private HmacSignatureService hmacSignatureService;
    @InjectMocks
    private BurnCoinApiService burnCoinApiService;
    private MockBurnCoinApiRequest mockBurnCoinApiRequest;
    private MockBurnCoinApiResponse mockBurnCoinApiResponse;
    @Mock
    private ReferAndRewardRepository referAndRewardRepository;
    private ObjectMapper objectMapper;
    @Mock
    Gson gson;

    @BeforeEach
    void setUp() {

        MockitoAnnotations.openMocks(this);
        mockBurnCoinApiRequest = new MockBurnCoinApiRequest();
        mockBurnCoinApiResponse = new MockBurnCoinApiResponse();
        when(propertiesConfig.getBurnApiClientId()).thenReturn("client-id");
        when(propertiesConfig.getBurnApiClientKey()).thenReturn("client-key");
        when(propertiesConfig.getBurnApiSubClientId()).thenReturn("sub-client-id");
        when(propertiesConfig.getBurnApiEncryptionKey()).thenReturn("encrption-key");
        when(propertiesConfig.getBurnApiClientSecret()).thenReturn("client-secret");
        objectMapper = new ObjectMapper();
        converter = new Converter(objectMapper, loggerUtils, gson);
        ReflectionTestUtils.setField(burnCoinApiService, "converter", converter);
    }

    @Test
    @DisplayName("burnCoinApiService_initiateAndConfirmOrder")
    void burnCoinApiService_initiateAndConfirmOrder() throws JsonProcessingException {
        CoinBurnRequest coinBurnRequest = mockBurnCoinApiRequest.getMockCoinBurnRequest();
        InitiateOrderResponse initiateOrderResponse = mockBurnCoinApiResponse.getInitiateOrderResponse();
        getToken();
        when(propertiesConfig.getBurnCoinInitiateOrderApiUrl()).thenReturn("http://api/initiate");
        when(propertiesConfig.getBurnCoinConfirmOrderApiUrl()).thenReturn("http://api/confirm");
        when(propertiesConfig.getBurnCoinOtp()).thenReturn("0123");
        ResponseEntity<String> responseEntity2 = ResponseEntity.ok().body("responseInitiateOrder");
        decryptForCoinBurn(initiateOrderResponse);
        when(restUtils.callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("http://api/initiate"), any(
                HttpHeaders.class), any(), any()
        )).thenReturn(responseEntity2);
        ResponseEntity<String> responseEntity3 = ResponseEntity.ok().body("responseConfirmOrder");
        when(restUtils.callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("http://api/confirm"), any(
                HttpHeaders.class), any(), any()
        )).thenReturn(responseEntity3);


        String result = burnCoinApiService.initiateAndConfirmOrder(coinBurnRequest);
        assertEquals("The transaction has been completed successfully.", result);
    }

    @Test
    @DisplayName("burnCoinApiService_confirmOrder")
    void confirmOrder() throws JsonProcessingException {

        ConfirmOrderRequest request = mockBurnCoinApiRequest.getMockConfirmOrderRequest();
        ConfirmOrderResponse confirmOrderResponse = mockBurnCoinApiResponse.getConfirmOrderResponse();
        when(propertiesConfig.getBurnCoinConfirmOrderApiUrl()).thenReturn("http://api/confirm");
        when(propertiesConfig.getBurnCoinOtp()).thenReturn("0123");
        ResponseEntity<String> responseEntity3 = ResponseEntity.ok().body("responseConfirmOrder");
        decryptForCoinBurn(confirmOrderResponse);
        when(restUtils.callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("http://api/confirm"), any(
                HttpHeaders.class), any(), any()
        )).thenReturn(responseEntity3);

        burnCoinApiService.confirmOrder("9876543210", request.getEpayId(), "token", propertiesConfig.getBurnApiClientId(),propertiesConfig.getBurnApiSubClientId(), propertiesConfig.getBurnApiClientKey());

        verify(restUtils, times(1)).callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("http://api/confirm"), any(
                HttpHeaders.class), any(), any());
    }

    @Test
    @DisplayName("burnCoinApiService_getBalanceCheck")
    void burnCoinApiService_getBalanceCheck() throws JsonProcessingException {
        BalanceCheckRequest balanceCheckRequest = mockBurnCoinApiRequest.getBalanceCheckRequest();
        BalanceApiResponse expectedBalanceApiResponse = mockBurnCoinApiResponse.getBalanceApiResponse();
        getToken();
        when(propertiesConfig.getBurnCoinBalanceApiUrl()).thenReturn("http://api/ibalance");
        ResponseEntity<String> responseEntity2 = ResponseEntity.ok().body("responseBalanceCheck");
        decryptForCoinBurn(expectedBalanceApiResponse);
        when(restUtils.callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("http://api/ibalance"), any(
                HttpHeaders.class), any(), any()
        )).thenReturn(responseEntity2);

        CheckBalanceDataResponse actualResponse = burnCoinApiService.getBalanceCheck(balanceCheckRequest);
        assertEquals(expectedBalanceApiResponse.getData(), actualResponse);
    }

    @Test
    @DisplayName("burnCoinApiService_getBalanceCheck_hmacSignatureException")
    void testGetBalanceCheck_hmacSignatureException() throws JsonProcessingException {
        BalanceCheckRequest balanceCheckRequest = mockBurnCoinApiRequest.getBalanceCheckRequest();
        getToken();
        ValidationException validationException = assertThrows(ValidationException.class, () -> burnCoinApiService.getBalanceCheck(balanceCheckRequest));
        assertEquals(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG.getMessage(), validationException.getMessage());
    }

    @Test
    @DisplayName("burnCoinApiService_initiateAndConfirmOrder_exception")
    void burnCoinApiService_initiateAndConfirmOrder_exception() throws JsonProcessingException {
        CoinBurnRequest coinBurnRequest = mockBurnCoinApiRequest.getMockCoinBurnRequest();
        getToken();
        ValidationException validationException = assertThrows(ValidationException.class, () -> burnCoinApiService.initiateAndConfirmOrder(coinBurnRequest));
        assertEquals(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG.getMessage(), validationException.getMessage());
    }

    void getToken() throws JsonProcessingException {
        SsoTokenResponse ssoTokenResponse = mockBurnCoinApiRequest.getSsoToken();
        ResponseEntity<String> responseEntity1 = ResponseEntity.ok().body("responseBody1");
        when(propertiesConfig.getSsoAccessTokenApiUrl()).thenReturn("tokenUrl");
        when(restUtils.callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("tokenUrl"), any(
                HttpHeaders.class), any(), any()
        )).thenReturn(responseEntity1);
        when(randomNumberUtility.getRandomNumberGenerate()).thenReturn("random-id");
        when(encryptDecryptUtil.decryptAESGCM(any(), any())).thenReturn(objectMapper.writeValueAsString(ssoTokenResponse));
    }

    void decryptForCoinBurn(Object object) throws JsonProcessingException {
        when(encryptDecryptUtil.decryptAESGCM(any(),
                any())).thenReturn(objectMapper.writeValueAsString(object));
    }
}