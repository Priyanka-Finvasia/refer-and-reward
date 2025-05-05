package com.finvasia.refer.reward.data.service;

import static com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import static com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.dto.RewardTransactionHistory;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import com.finvasia.refer.reward.data.dto.TransactionHistoryResponse;
import com.finvasia.refer.reward.data.mockObjects.TransactionHistoryMockResponse;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.finvasia.refer.reward.data.util.ValidationUtil;
import com.google.gson.Gson;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;

class RewardTransactionHistoryServiceImplTest {

    private EncryptDecryptUtil encryptDecryptUtil;
    private Converter converter;
    private PropertiesConfig propertiesConfig;
    private LoggerUtils loggerUtils;
    private RestUtils restUtils;
    private Gson gson;
    private UserProfile userProfile;
    private RewardTransactionHistoryServiceImpl transactionHistoryService;
    private HttpServletRequest httpServletRequest;
    private TransactionHistoryMockResponse transactionHistoryResponseMock;
    @BeforeEach
    void setUp() {
        encryptDecryptUtil = mock(EncryptDecryptUtil.class);
        converter = mock(Converter.class);
        propertiesConfig = mock(PropertiesConfig.class);
        loggerUtils = mock(LoggerUtils.class);
        restUtils = mock(RestUtils.class);
        gson = mock(Gson.class);
        userProfile = mock(UserProfile.class);
        httpServletRequest = mock(HttpServletRequest.class);
        ValidationUtil validationUtil = mock(ValidationUtil.class);
        Converter converterUtil = mock(Converter.class);
        HmacSignatureService hmacSignatureService = mock(HmacSignatureService.class);
        transactionHistoryService = new RewardTransactionHistoryServiceImpl(encryptDecryptUtil, converter, propertiesConfig, loggerUtils, restUtils,
            userProfile,
            validationUtil, converterUtil, hmacSignatureService, gson);

        when(propertiesConfig.getSsoAccessTokenApiUrl()).thenReturn("sso/token");
        when(propertiesConfig.getSsoTokenClientId()).thenReturn("testClientId");
        when(propertiesConfig.getSsoResponseEncryptionKey()).thenReturn("testEncryptionKey");
        when(propertiesConfig.getStatementApiUrl()).thenReturn("statement/user/{userId}");
        when(userProfile.getMobileNumber()).thenReturn("9876543210");
        when(converter.getUserIpAddrress(httpServletRequest)).thenReturn("127.0.0.1");
        transactionHistoryResponseMock = new TransactionHistoryMockResponse();
    }

    @Test
    void getTransactionHistorySuccessWithStatements() {
        TransactionHistoryRequest request = transactionHistoryResponseMock.getTransactionRequest();

        when(converter.generateHmacSignature(anyString(), eq("sso/token"), eq("POST"))).thenReturn("testHmacSso");
        when(restUtils.callRestApi(eq(HttpMethod.POST), eq("sso/token"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn("encryptedSsoResponse");
        when(encryptDecryptUtil.decryptionSsoResponse("encryptedSsoResponse", "testEncryptionKey".getBytes())).thenReturn( transactionHistoryResponseMock.getMockAccessTokenJsonString());
        when(gson.fromJson( transactionHistoryResponseMock.getMockAccessTokenJsonString(), Map.class)).thenReturn(transactionHistoryResponseMock.getSsoResponseMap());
        when(converter.generateHmacSignature(anyString(), eq("statement/user/9876543210"), eq("GET"))).thenReturn("testHmacStatement");
        when(encryptDecryptUtil.encryptionSsoRequest(anyString(), eq("testEncryptionKey".getBytes()))).thenReturn("encryptedRequest");
        when(restUtils.callRestApi(eq(HttpMethod.GET), eq("statement/user/9876543210?offset"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn("encryptedStatementResponse");
        when(encryptDecryptUtil.decryptionSsoResponse("encryptedStatementResponse", "testEncryptionKey".getBytes())).thenReturn(transactionHistoryResponseMock.getDecryptedResponse());
        when(gson.fromJson(transactionHistoryResponseMock.getDecryptedResponse(), TransactionHistoryResponse.class)).thenReturn(transactionHistoryResponseMock.transactionHistoryResponse());

        RewardTransactionHistory result = transactionHistoryService.getRewardTransactionHistory(request, httpServletRequest);

        assertEquals(0, result.getBoostList().size());

        assertTrue(result.getCashBackList().isEmpty());

        ArgumentCaptor<HttpHeaders> headersCaptorSso = ArgumentCaptor.forClass(HttpHeaders.class);
        verify(restUtils, times(1)).callRestApi(eq(HttpMethod.POST), eq("sso/token"), headersCaptorSso.capture(), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR));
        assertEquals("testClientId", headersCaptorSso.getValue().get(StringConstants.CLIENT_ID).get(0));
        assertEquals("testHmacSso", headersCaptorSso.getValue().get(StringConstants.SIGN_AUTH).get(0));

    }


    @Test
    void getTransactionHistorySuccessWithNoStatements() {
        TransactionHistoryRequest request = transactionHistoryResponseMock.getTransactionRequest();

        when(converter.generateHmacSignature(anyString(), eq("sso/token"), eq("POST"))).thenReturn("testHmacSso");
        when(restUtils.callRestApi(eq(HttpMethod.POST), eq("sso/token"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn("encryptedSsoResponse");
        when(encryptDecryptUtil.decryptionSsoResponse("encryptedSsoResponse", "testEncryptionKey".getBytes())).thenReturn( transactionHistoryResponseMock.getMockAccessTokenJsonString());
        when(gson.fromJson( transactionHistoryResponseMock.getMockAccessTokenJsonString(), Map.class)).thenReturn(transactionHistoryResponseMock.getSsoResponseMap());
        when(converter.generateHmacSignature(anyString(), eq("statement/user/9876543210?offset=0&limit=10"), eq("GET"))).thenReturn("testHmacStatement");
        when(encryptDecryptUtil.encryptionSsoRequest(anyString(), eq("testEncryptionKey".getBytes()))).thenReturn("encryptedRequest");
        when(restUtils.callRestApi(eq(HttpMethod.GET), eq("statement/user/9876543210?offset=0&limit=10"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn("encryptedStatementResponse");
        when(encryptDecryptUtil.decryptionSsoResponse("encryptedStatementResponse", "testEncryptionKey".getBytes())).thenReturn(transactionHistoryResponseMock.getDecryptedResponse());
        when(gson.fromJson(transactionHistoryResponseMock.getDecryptedResponse(), TransactionHistoryResponse.class)).thenReturn(transactionHistoryResponseMock.transactionHistoryResponse());

        RewardTransactionHistory result = transactionHistoryService.getRewardTransactionHistory(request, httpServletRequest);

        ArgumentCaptor<HttpHeaders> headersCaptorSso = ArgumentCaptor.forClass(HttpHeaders.class);
        verify(restUtils, times(1)).callRestApi(eq(HttpMethod.POST), eq("sso/token"), headersCaptorSso.capture(), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR));
        assertEquals("testClientId", headersCaptorSso.getValue().get(StringConstants.CLIENT_ID).get(0));
        assertEquals("testHmacSso", headersCaptorSso.getValue().get(StringConstants.SIGN_AUTH).get(0));
    }

    @Test
    void getTransactionHistorySuccessWithDateRange() { 
        

        when(converter.generateHmacSignature(anyString(), eq("sso/token"), eq("POST"))).thenReturn("testHmacSso");
        when(restUtils.callRestApi(eq(HttpMethod.POST), eq("sso/token"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn("encryptedSsoResponse");
        when(encryptDecryptUtil.decryptionSsoResponse("encryptedSsoResponse", "testEncryptionKey".getBytes())).thenReturn(transactionHistoryResponseMock.getMockAccessTokenJsonString());
        when(gson.fromJson(transactionHistoryResponseMock.getMockAccessTokenJsonString(), Map.class)).thenReturn(transactionHistoryResponseMock.getSsoResponseMap());
        when(converter.generateHmacSignature(anyString(), eq("statement/user/9876543210?start=1678416000000&end=1679020800000&offset=0&limit=10"), eq("GET"))).thenReturn("testHmacStatement");
        when(encryptDecryptUtil.encryptionSsoRequest(anyString(), eq("testEncryptionKey".getBytes()))).thenReturn("encryptedRequest");
        when(restUtils.callRestApi(eq(HttpMethod.GET), eq("statement/user/9876543210?start=1678416000000&end=1679020800000&offset=0&limit=10"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn( "encryptedStatementResponse");
        when(encryptDecryptUtil.decryptionSsoResponse( "encryptedStatementResponse", "testEncryptionKey".getBytes())).thenReturn(transactionHistoryResponseMock.getDecryptedResponse());
        when(gson.fromJson(transactionHistoryResponseMock.getDecryptedResponse(), TransactionHistoryResponse.class)).thenReturn(transactionHistoryResponseMock.transactionHistoryResponse());
        RewardTransactionHistory result = transactionHistoryService.getRewardTransactionHistory(transactionHistoryResponseMock.transactionHistoryRequest(), httpServletRequest);

        assertEquals(0, result.getBoostList().size());
        ArgumentCaptor<String> apiUrlCaptor = ArgumentCaptor.forClass(String.class);
        verify(restUtils, times(1)).callRestApi(eq(HttpMethod.GET), apiUrlCaptor.capture(), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR));

    }

    @Test
    void getTransactionHistoryStatementApiCallFails() {
        TransactionHistoryRequest request = transactionHistoryResponseMock.getTransactionRequest();

        when(converter.generateHmacSignature(anyString(), eq("sso/token"), eq("POST"))).thenReturn("testHmacSso");
        when(restUtils.callRestApi(eq(HttpMethod.POST), eq("sso/token"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn("encryptedSsoResponse");
        when(encryptDecryptUtil.decryptionSsoResponse("encryptedSsoResponse", "testEncryptionKey".getBytes())).thenReturn(transactionHistoryResponseMock.getMockAccessTokenJsonString());
        when(gson.fromJson(transactionHistoryResponseMock.getMockAccessTokenJsonString(), Map.class)).thenReturn(transactionHistoryResponseMock.getSsoResponseMap());
        when(converter.generateHmacSignature(anyString(), eq("statement/user/9876543210?offset=0&limit=10"), eq("GET"))).thenReturn("testHmacStatement");
        when(encryptDecryptUtil.encryptionSsoRequest(anyString(), eq("testEncryptionKey".getBytes()))).thenReturn("encryptedRequest");
        when(restUtils.callRestApi(eq(HttpMethod.GET), eq("statement/user/9876543210?offset=0&limit=10"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenThrow(new RuntimeException("Statement API failed"));

        RewardTransactionHistory result = transactionHistoryService.getRewardTransactionHistory(request, httpServletRequest);

        assertTrue(result.getCashBackList().isEmpty());
        ArgumentCaptor<HttpHeaders> headersCaptorSso = ArgumentCaptor.forClass(HttpHeaders.class);
        verify(restUtils, times(1)).callRestApi(eq(HttpMethod.POST), eq("sso/token"), headersCaptorSso.capture(), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR));
        assertEquals("testClientId", headersCaptorSso.getValue().get(StringConstants.CLIENT_ID).get(0));
        assertEquals("testHmacSso", headersCaptorSso.getValue().get(StringConstants.SIGN_AUTH).get(0));
    }

}
