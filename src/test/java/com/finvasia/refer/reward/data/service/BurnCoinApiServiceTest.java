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
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.dto.BalanceApiResponse;
import com.finvasia.refer.reward.data.dto.BalanceCheckRequest;
import com.finvasia.refer.reward.data.dto.CheckBalanceDataResponse;
import com.finvasia.refer.reward.data.dto.CoinBurnRequest;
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

class BurnCoinApiServiceTest{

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

     private ObjectMapper objectMapper;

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
        objectMapper =new ObjectMapper();
        converter = new Converter(objectMapper, loggerUtils);
        ReflectionTestUtils.setField(burnCoinApiService,"converter", converter);
    }

    @Test
    @DisplayName("burnCoinApiService_initiateAndConfirmOrder")
    void burnCoinApiService_initiateAndConfirmOrder() throws JsonProcessingException {
        CoinBurnRequest coinBurnRequest = mockBurnCoinApiRequest.getMockCoinBurnRequest();
        SsoTokenResponse ssoTokenResponse = mockBurnCoinApiRequest.getSsoToken();
        InitiateOrderResponse initiateOrderResponse = mockBurnCoinApiResponse.getInitiateOrderResponse();
        ResponseEntity<String> responseEntity1 = ResponseEntity.ok().body("responseBody1");

        when(propertiesConfig.getSsoAccessTokenApiUrl()).thenReturn("tokenUrl");
        when(restUtils.callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("tokenUrl"), any(
            HttpHeaders.class), any(),any()
        )).thenReturn(responseEntity1);
        when(randomNumberUtility.getRandomNumberGenerate()).thenReturn("random-id");
        when(encryptDecryptUtil.decryptionSsoResponse(any(), any())).thenReturn(objectMapper.writeValueAsString(ssoTokenResponse));

        when(propertiesConfig.getBurnCoinInitiateOrderApiUrl()).thenReturn("http://api/initiate");
        when(propertiesConfig.getBurnCoinConfirmOrderApiUrl()).thenReturn("http://api/confirm");
        when(propertiesConfig.getBurnCoinOtp()).thenReturn("0123");
        //when(propertiesConfig.getBurnCoinConfirmOrderSuccess()).thenReturn("The transaction has been completed successfully.");
        ResponseEntity<String> responseEntity2 = ResponseEntity.ok().body("responseInitiateOrder");
        when(encryptDecryptUtil.decryptForCoinBurn(any(),
            any())).thenReturn(objectMapper.writeValueAsString(initiateOrderResponse));

         when(restUtils.callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("http://api/initiate"), any(
                HttpHeaders.class), any(),any()
        )).thenReturn(responseEntity2);
        ResponseEntity<String> responseEntity3 = ResponseEntity.ok().body("responseConfirmOrder");
        when(restUtils.callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("http://api/confirm"), any(
            HttpHeaders.class), any(),any()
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
        when(encryptDecryptUtil.decryptForCoinBurn(any(),
            any())).thenReturn(objectMapper.writeValueAsString(confirmOrderResponse));

        when(restUtils.callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("http://api/confirm"), any(
            HttpHeaders.class), any(),any()
        )).thenReturn(responseEntity3);

        burnCoinApiService.confirmOrder(request.getEpayId(), "token");

        verify(restUtils, times(1)).callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("http://api/confirm"), any(
            HttpHeaders.class), any(),any());
    }

    @Test
    @DisplayName("burnCoinApiService_getBalanceCheck")
    void burnCoinApiService_getBalanceCheck() throws JsonProcessingException {
        BalanceCheckRequest balanceCheckRequest = mockBurnCoinApiRequest.getBalanceCheckRequest();
        SsoTokenResponse ssoTokenResponse = mockBurnCoinApiRequest.getSsoToken();
        BalanceApiResponse expectedBalanceApiResponse = mockBurnCoinApiResponse.getBalanceApiResponse();
        ResponseEntity<String> responseEntity1 = ResponseEntity.ok().body("responseBody1");

        when(propertiesConfig.getSsoAccessTokenApiUrl()).thenReturn("tokenUrl");
        when(restUtils.callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("tokenUrl"), any(
            HttpHeaders.class), any(),any()
        )).thenReturn(responseEntity1);
        when(randomNumberUtility.getRandomNumberGenerate()).thenReturn("random-id");
        when(encryptDecryptUtil.decryptionSsoResponse(any(), any())).thenReturn(objectMapper.writeValueAsString(ssoTokenResponse));

        when(propertiesConfig.getBurnCoinBalanceApiUrl()).thenReturn("http://api/ibalance");
        ResponseEntity<String> responseEntity2 = ResponseEntity.ok().body("responseBalanceCheck");
        when(encryptDecryptUtil.decryptForCoinBurn(any(),
            any())).thenReturn(objectMapper.writeValueAsString(expectedBalanceApiResponse));

        when(restUtils.callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("http://api/ibalance"), any(
            HttpHeaders.class), any(),any()
        )).thenReturn(responseEntity2);

        CheckBalanceDataResponse actualResponse = burnCoinApiService.getBalanceCheck(balanceCheckRequest);
        assertEquals(expectedBalanceApiResponse.getData(), actualResponse);
    }

    @Test
    @DisplayName("burnCoinApiService_getBalanceCheck_hmacSignatureException")
    void testGetBalanceCheck_hmacSignatureException() throws JsonProcessingException {
        BalanceCheckRequest balanceCheckRequest = mockBurnCoinApiRequest.getBalanceCheckRequest();
        SsoTokenResponse ssoTokenResponse = mockBurnCoinApiRequest.getSsoToken();

        when(propertiesConfig.getSsoAccessTokenApiUrl()).thenReturn("tokenUrl");
        ResponseEntity<String> responseEntity1 = ResponseEntity.ok().body("responseBody1");

        when(restUtils.callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("tokenUrl"), any(
            HttpHeaders.class), any(),any()
        )).thenReturn(responseEntity1);
        when(encryptDecryptUtil.decryptionSsoResponse(any(), any())).thenReturn(objectMapper.writeValueAsString(ssoTokenResponse));

       ValidationException validationException =assertThrows(ValidationException.class, ()-> burnCoinApiService.getBalanceCheck(balanceCheckRequest));
       assertEquals(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG.getMessage(), validationException.getMessage());
    }

    @Test
    @DisplayName("burnCoinApiService_initiateAndConfirmOrder_exception")
    void burnCoinApiService_initiateAndConfirmOrder_exception() throws JsonProcessingException {
        CoinBurnRequest coinBurnRequest = mockBurnCoinApiRequest.getMockCoinBurnRequest();
        SsoTokenResponse ssoTokenResponse = mockBurnCoinApiRequest.getSsoToken();
        ResponseEntity<String> responseEntity1 = ResponseEntity.ok().body("responseBody1");

        when(propertiesConfig.getSsoAccessTokenApiUrl()).thenReturn("tokenUrl");
        when(restUtils.callRestApiGetResponseEntity(any(HttpMethod.class), ArgumentMatchers.eq("tokenUrl"), any(
            HttpHeaders.class), any(),any()
        )).thenReturn(responseEntity1);
        when(randomNumberUtility.getRandomNumberGenerate()).thenReturn("random-id");
        when(encryptDecryptUtil.decryptionSsoResponse(any(), any())).thenReturn(objectMapper.writeValueAsString(ssoTokenResponse));
        ValidationException validationException =assertThrows(ValidationException.class, ()->burnCoinApiService.initiateAndConfirmOrder(coinBurnRequest));
        assertEquals(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG.getMessage(), validationException.getMessage());

    }
}