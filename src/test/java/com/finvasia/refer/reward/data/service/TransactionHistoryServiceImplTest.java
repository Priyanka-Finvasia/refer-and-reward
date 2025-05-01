//package com.finvasia.refer.reward.data.service;
//
//import static com.finvasia.refer.reward.data.constants.Constants.StringConstants;
//import static com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR;
//import static org.junit.jupiter.api.Assertions.assertEquals;
//import static org.junit.jupiter.api.Assertions.assertTrue;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.ArgumentMatchers.anyString;
//import static org.mockito.ArgumentMatchers.eq;
//import static org.mockito.Mockito.mock;
//import static org.mockito.Mockito.times;
//import static org.mockito.Mockito.verify;
//import static org.mockito.Mockito.when;
//
//import com.finvasia.common.enums.LogLevelEnum;
//import com.finvasia.common.logging.LoggerUtils;
//import com.finvasia.common.utils.RestUtils;
//import com.finvasia.refer.reward.data.config.PropertiesConfig;
//import com.finvasia.refer.reward.data.dto.RewardTransactionHistory;
//import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
//import com.finvasia.refer.reward.data.dto.TransactionHistoryResponse;
//import com.finvasia.refer.reward.data.model.UserProfile;
//import com.finvasia.refer.reward.data.util.Converter;
//import com.finvasia.refer.reward.data.util.DateTimeUtils;
//import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
//import com.google.gson.Gson;
//import jakarta.servlet.http.HttpServletRequest;
//import java.time.LocalDateTime;
//import java.time.Month;
//import java.util.HashMap;
//import java.util.Map;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.mockito.ArgumentCaptor;
//import org.springframework.http.HttpEntity;
//import org.springframework.http.HttpHeaders;
//import org.springframework.http.HttpMethod;
//
//class TransactionHistoryServiceImplTest {
//
//    private EncryptDecryptUtil encryptDecryptUtil;
//    private Converter converter;
//    private PropertiesConfig propertiesConfig;
//    private LoggerUtils loggerUtils;
//    private RestUtils restUtils;
//    private Gson gson;
//    private UserProfile userProfile;
//    private TransactionHistoryServiceImpl transactionHistoryService;
//    private HttpServletRequest httpServletRequest;
//
//    @BeforeEach
//    void setUp() {
//        encryptDecryptUtil = mock(EncryptDecryptUtil.class);
//        converter = mock(Converter.class);
//        propertiesConfig = mock(PropertiesConfig.class);
//        loggerUtils = mock(LoggerUtils.class);
//        restUtils = mock(RestUtils.class);
//        gson = mock(Gson.class);
//        userProfile = mock(UserProfile.class);
//        httpServletRequest = mock(HttpServletRequest.class);
//        transactionHistoryService = new TransactionHistoryServiceImpl(encryptDecryptUtil, converter, propertiesConfig, loggerUtils, restUtils, gson, userProfile);
//
//        when(propertiesConfig.getSsoAccessTokenApiUrl()).thenReturn("sso/token");
//        when(propertiesConfig.getSsoTokenClientId()).thenReturn("testClientId");
//        when(propertiesConfig.getSsoResponseEncryptionKey()).thenReturn("testEncryptionKey");
//        when(propertiesConfig.getStatementApiUrl()).thenReturn("statement/user/{userId}");
//        when(userProfile.getMobileNumber()).thenReturn("9876543210");
//        when(converter.getUserIpAddrress(httpServletRequest)).thenReturn("127.0.0.1");
//    }
//
//    @Test
//    void getTransactionHistory_successWithStatements() {
//        TransactionHistoryRequest request = new TransactionHistoryRequest();
//        request.setPageNumber("0");
//        request.setPageSize("10");
//
//        String ssoResponse = "encryptedSsoResponse";
//        String decryptedSsoResponse = "{\"Data\":{\"access_token\":\"testAccessToken\"}}";
//        String statementResponse = "encryptedStatementResponse";
//        String decryptedStatementResponse = "{\"success\":true,\"statementResponses\":[{\"timestamp\":1678886400000,\"description\":\"Test Transaction\",\"amount\":100.0}]}";
//        Map<String, Object> ssoResponseMap = new HashMap<>();
//        Map<String, Object> dataMap = new HashMap<>();
//        dataMap.put("access_token", "testAccessToken");
//        ssoResponseMap.put("Data", dataMap);
//
//        when(converter.generateHmacSignature(anyString(), eq("sso/token"), eq("POST"))).thenReturn("testHmacSso");
//        when(restUtils.callRestApi(eq(HttpMethod.POST), eq("sso/token"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn(ssoResponse);
//        when(encryptDecryptUtil.decryptionSsoResponse(ssoResponse, "testEncryptionKey".getBytes())).thenReturn(decryptedSsoResponse);
//        when(gson.fromJson(decryptedSsoResponse, Map.class)).thenReturn(ssoResponseMap);
//        when(converter.generateHmacSignature(anyString(), eq("statement/user/9876543210?offset=0&limit=10"), eq("GET"))).thenReturn("testHmacStatement");
//        when(encryptDecryptUtil.encryptionSsoRequest(anyString(), eq("testEncryptionKey".getBytes()))).thenReturn("encryptedRequest");
//        when(restUtils.callRestApi(eq(HttpMethod.GET), eq("statement/user/9876543210?offset=0&limit=10"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn(statementResponse);
//        when(encryptDecryptUtil.decryptionSsoResponse(statementResponse, "testEncryptionKey".getBytes())).thenReturn(decryptedStatementResponse);
//      //  when(gson.fromJson(decryptedStatementResponse, TransactionHistoryResponse.class)).thenReturn(new TransactionHistoryResponse(true, List.of(new StatementResponse(1678886400000L, "Test Transaction", 100.0))));
//
//        RewardTransactionHistory result = transactionHistoryService.getTransactionHistory(request, httpServletRequest);
//
//        assertEquals(1, result.getBoostList().size());
//        assertEquals("Test Transaction", result.getBoostList().get(0).getDescription());
//        assertEquals(LocalDateTime.of(2023, Month.MARCH, 15, 0, 0), result.getBoostList().get(0).getTransactionDate());
//        assertTrue(result.getCashBackList().isEmpty());
//
//        ArgumentCaptor<HttpHeaders> headersCaptorSso = ArgumentCaptor.forClass(HttpHeaders.class);
//        verify(restUtils, times(1)).callRestApi(eq(HttpMethod.POST), eq("sso/token"), headersCaptorSso.capture(), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR));
//        assertEquals("testClientId", headersCaptorSso.getValue().get(StringConstants.CLIENT_ID).get(0));
//        assertEquals("testHmacSso", headersCaptorSso.getValue().get(StringConstants.SIGN_AUTH).get(0));
//
//        ArgumentCaptor<HttpHeaders> headersCaptorStatement = ArgumentCaptor.forClass(HttpHeaders.class);
//        verify(restUtils, times(1)).callRestApi(eq(HttpMethod.GET), eq("statement/user/9876543210?offset=0&limit=10"), headersCaptorStatement.capture(), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR));
//        assertEquals("testClientId", headersCaptorStatement.getValue().get(StringConstants.CLIENT_ID).get(0));
//        assertEquals("testHmacStatement", headersCaptorStatement.getValue().get(StringConstants.SIGN_AUTH).get(0));
//        assertEquals("Bearer testAccessToken", headersCaptorStatement.getValue().get("Authorization").get(0));
//        assertEquals("127.0.0.1", headersCaptorStatement.getValue().get("user_ip").get(0));
//
//        verify(encryptDecryptUtil, times(1)).decryptionSsoResponse(ssoResponse, "testEncryptionKey".getBytes());
//        verify(encryptDecryptUtil, times(1)).encryptionSsoRequest(anyString(), "testEncryptionKey".getBytes());
//        verify(encryptDecryptUtil, times(1)).decryptionSsoResponse(statementResponse, "testEncryptionKey".getBytes());
//        verify(loggerUtils, times(1)).printLogStatement(eq(LogLevelEnum.INFO), eq("statement decrypted response: {}"), eq(decryptedStatementResponse));
//        verify(loggerUtils, times(1)).printLogStatement(eq(LogLevelEnum.INFO), eq("transactionHistoryResponse : {}"), any(TransactionHistoryResponse.class));
//    }
//
//    @Test
//    void getTransactionHistory_successWithNoStatements() {
//        TransactionHistoryRequest request = new TransactionHistoryRequest();
//        request.setPageNumber("0");
//        request.setPageSize("10");
//
//        String ssoResponse = "encryptedSsoResponse";
//        String decryptedSsoResponse = "{\"Data\":{\"access_token\":\"testAccessToken\"}}";
//        String statementResponse = "encryptedStatementResponse";
//        String decryptedStatementResponse = "{\"success\":true,\"statementResponses\":[]}";
//        Map<String, Object> ssoResponseMap = new HashMap<>();
//        Map<String, Object> dataMap = new HashMap<>();
//        dataMap.put("access_token", "testAccessToken");
//        ssoResponseMap.put("Data", dataMap);
//
//        when(converter.generateHmacSignature(anyString(), eq("sso/token"), eq("POST"))).thenReturn("testHmacSso");
//        when(restUtils.callRestApi(eq(HttpMethod.POST), eq("sso/token"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn(ssoResponse);
//        when(encryptDecryptUtil.decryptionSsoResponse(ssoResponse, "testEncryptionKey".getBytes())).thenReturn(decryptedSsoResponse);
//        when(gson.fromJson(decryptedSsoResponse, Map.class)).thenReturn(ssoResponseMap);
//        when(converter.generateHmacSignature(anyString(), eq("statement/user/9876543210?offset=0&limit=10"), eq("GET"))).thenReturn("testHmacStatement");
//        when(encryptDecryptUtil.encryptionSsoRequest(anyString(), eq("testEncryptionKey".getBytes()))).thenReturn("encryptedRequest");
//        when(restUtils.callRestApi(eq(HttpMethod.GET), eq("statement/user/9876543210?offset=0&limit=10"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn(statementResponse);
//        when(encryptDecryptUtil.decryptionSsoResponse(statementResponse, "testEncryptionKey".getBytes())).thenReturn(decryptedStatementResponse);
//       // when(gson.fromJson(decryptedStatementResponse, TransactionHistoryResponse.class)).thenReturn(new TransactionHistoryResponse(true, Collections.emptyList()));
//
//        RewardTransactionHistory result = transactionHistoryService.getTransactionHistory(request, httpServletRequest);
//
//        assertTrue(result.getBoostList().isEmpty());
//        assertTrue(result.getCashBackList().isEmpty());
//    }
//
//    @Test
//    void getTransactionHistory_successWithDateRange() {
//        TransactionHistoryRequest request = new TransactionHistoryRequest();
//        request.setStartDate("2023-03-10");
//        request.setEndDate("2023-03-16");
//        request.setPageNumber("0");
//        request.setPageSize("10");
//
//        when(DateTimeUtils.convertStringDateToTimeStamp("2023-03-10")).thenReturn("1678416000000");
//        when(DateTimeUtils.convertStringDateToTimeStamp("2023-03-16")).thenReturn("1679020800000");
//
//        String ssoResponse = "encryptedSsoResponse";
//        String decryptedSsoResponse = "{\"Data\":{\"access_token\":\"testAccessToken\"}}";
//        String statementResponse = "encryptedStatementResponse";
//        String decryptedStatementResponse = "{\"success\":true,\"statementResponses\":[{\"timestamp\":1678886400000,\"description\":\"Test Transaction\",\"amount\":100.0}]}";
//        Map<String, Object> ssoResponseMap = new HashMap<>();
//        Map<String, Object> dataMap = new HashMap<>();
//        dataMap.put("access_token", "testAccessToken");
//        ssoResponseMap.put("Data", dataMap);
//
//        when(converter.generateHmacSignature(anyString(), eq("sso/token"), eq("POST"))).thenReturn("testHmacSso");
//        when(restUtils.callRestApi(eq(HttpMethod.POST), eq("sso/token"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn(ssoResponse);
//        when(encryptDecryptUtil.decryptionSsoResponse(ssoResponse, "testEncryptionKey".getBytes())).thenReturn(decryptedSsoResponse);
//        when(gson.fromJson(decryptedSsoResponse, Map.class)).thenReturn(ssoResponseMap);
//        when(converter.generateHmacSignature(anyString(), eq("statement/user/9876543210?start=1678416000000&end=1679020800000&offset=0&limit=10"), eq("GET"))).thenReturn("testHmacStatement");
//        when(encryptDecryptUtil.encryptionSsoRequest(anyString(), eq("testEncryptionKey".getBytes()))).thenReturn("encryptedRequest");
//        when(restUtils.callRestApi(eq(HttpMethod.GET), eq("statement/user/9876543210?start=1678416000000&end=1679020800000&offset=0&limit=10"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn(statementResponse);
//        when(encryptDecryptUtil.decryptionSsoResponse(statementResponse, "testEncryptionKey".getBytes())).thenReturn(decryptedStatementResponse);
//      //  when(gson.fromJson(decryptedStatementResponse, TransactionHistoryResponse.class)).thenReturn(new TransactionHistoryResponse(true, List.of(new StatementResponse(1678886400000L, "Test Transaction", 100.0))));
//
//        RewardTransactionHistory result = transactionHistoryService.getTransactionHistory(request, httpServletRequest);
//
//        assertEquals(1, result.getBoostList().size());
//        ArgumentCaptor<String> apiUrlCaptor = ArgumentCaptor.forClass(String.class);
//        verify(restUtils, times(1)).callRestApi(eq(HttpMethod.GET), apiUrlCaptor.capture(), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR));
//        assertEquals("statement/user/9876543210?start=1678416000000&end=1679020800000&offset=0&limit=10", apiUrlCaptor.getValue());
//    }
//
//    @Test
//    void getTransactionHistory_statementApiCallFails() {
//        TransactionHistoryRequest request = new TransactionHistoryRequest();
//        request.setPageNumber("0");
//        request.setPageSize("10");
//
//        String ssoResponse = "encryptedSsoResponse";
//        String decryptedSsoResponse = "{\"Data\":{\"access_token\":\"testAccessToken\"}}";
//        Map<String, Object> ssoResponseMap = new HashMap<>();
//        Map<String, Object> dataMap = new HashMap<>();
//        dataMap.put("access_token", "testAccessToken");
//        ssoResponseMap.put("Data", dataMap);
//
//        when(converter.generateHmacSignature(anyString(), eq("sso/token"), eq("POST"))).thenReturn("testHmacSso");
//        when(restUtils.callRestApi(eq(HttpMethod.POST), eq("sso/token"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn(ssoResponse);
//        when(encryptDecryptUtil.decryptionSsoResponse(ssoResponse, "testEncryptionKey".getBytes())).thenReturn(decryptedSsoResponse);
//        when(gson.fromJson(decryptedSsoResponse, Map.class)).thenReturn(ssoResponseMap);
//        when(converter.generateHmacSignature(anyString(), eq("statement/user/9876543210?offset=0&limit=10"), eq("GET"))).thenReturn("testHmacStatement");
//        when(encryptDecryptUtil.encryptionSsoRequest(anyString(), eq("testEncryptionKey".getBytes()))).thenReturn("encryptedRequest");
//        when(restUtils.callRestApi(eq(HttpMethod.GET), eq("statement/user/9876543210?offset=0&limit=10"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenThrow(new RuntimeException("Statement API failed"));
//
//        RewardTransactionHistory result = transactionHistoryService.getTransactionHistory(request, httpServletRequest);
//
//        boolean empty = result.getBoostList().isEmpty();
//        assertTrue(result.getCashBackList().isEmpty());
//
//        ArgumentCaptor<HttpHeaders> headersCaptorSso = ArgumentCaptor.forClass(HttpHeaders.class);
//        verify(restUtils, times(1)).callRestApi(eq(HttpMethod.POST), eq("sso/token"), headersCaptorSso.capture(), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR));
//        assertEquals("testClientId", headersCaptorSso.getValue().get(StringConstants.CLIENT_ID).get(0));
//        assertEquals("testHmacSso", headersCaptorSso.getValue().get(StringConstants.SIGN_AUTH).get(0));
//
//        ArgumentCaptor<HttpHeaders> headersCaptorStatement = ArgumentCaptor.forClass(HttpHeaders.class);
//        verify(restUtils, times(1)).callRestApi(eq(HttpMethod.GET), eq("statement/user/9876543210?offset=0&limit=10"), headersCaptorStatement.capture(), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR));
//        assertEquals("testClientId", headersCaptorStatement.getValue().get(StringConstants.CLIENT_ID).get(0));
//        assertEquals("testHmacStatement", headersCaptorStatement.getValue().get(StringConstants.SIGN_AUTH).get(0));
//        assertEquals("Bearer testAccessToken", headersCaptorStatement.getValue().get("Authorization").get(0));
//        assertEquals("127.0.0.1", headersCaptorStatement.getValue().get("user_ip").get(0));
//
//        verify(encryptDecryptUtil, times(1)).decryptionSsoResponse(ssoResponse, "testEncryptionKey".getBytes());
//        verify(encryptDecryptUtil, times(1)).encryptionSsoRequest(anyString(), "testEncryptionKey".getBytes());
//        // Statement decryption should still be attempted even if the call fails
//        verify(encryptDecryptUtil, times(1)).decryptionSsoResponse(any(), eq("testEncryptionKey".getBytes()));
//        verify(loggerUtils, times(1)).printLogStatement(eq(LogLevelEnum.INFO), eq("statement decrypted response: {}"), any());
//        verify(loggerUtils, times(1)).printLogStatement(eq(LogLevelEnum.INFO), eq("transactionHistoryResponse : {}"), any(RewardTransactionHistory.class));
//    }
//
//    @Test
//    void getTransactionHistory_ssoApiCallFails() {
//        TransactionHistoryRequest request = new TransactionHistoryRequest();
//        request.setPageNumber("0");
//        request.setPageSize("10");
//
//        when(converter.generateHmacSignature(anyString(), eq("sso/token"), eq("POST"))).thenReturn("testHmacSso");
//        when(restUtils.callRestApi(eq(HttpMethod.POST), eq("sso/token"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenThrow(new RuntimeException("SSO API failed"));
//
//        RewardTransactionHistory result = transactionHistoryService.getTransactionHistory(request, httpServletRequest);
//
//        assertTrue(result.getBoostList().isEmpty());
//        assertTrue(result.getCashBackList().isEmpty());
//
//        ArgumentCaptor<HttpHeaders> headersCaptorSso = ArgumentCaptor.forClass(HttpHeaders.class);
//        verify(restUtils, times(1)).callRestApi(eq(HttpMethod.POST), eq("sso/token"), headersCaptorSso.capture(), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR));
//        assertEquals("testClientId", headersCaptorSso.getValue().get(StringConstants.CLIENT_ID).get(0));
//        assertEquals("testHmacSso", headersCaptorSso.getValue().get(StringConstants.SIGN_AUTH).get(0));
//
//        // Ensure statement API is not called if SSO fails
//        verify(restUtils, times(0)).callRestApi(eq(HttpMethod.GET), anyString(), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR));
//
//        // Ensure decryption of SSO response is not attempted
//        verify(encryptDecryptUtil, times(0)).decryptionSsoResponse(anyString(), any());
//        verify(encryptDecryptUtil, times(0)).encryptionSsoRequest(anyString(), any());
//        verify(encryptDecryptUtil, times(0)).decryptionSsoResponse(any(), any());
//        verify(loggerUtils, times(1)).printLogStatement(eq(LogLevelEnum.INFO), eq("transactionHistoryResponse : {}"), any(RewardTransactionHistory.class));
//    }
//
//    @Test
//    void getTransactionHistory_ssoResponseDecryptionFails() {
//        TransactionHistoryRequest request = new TransactionHistoryRequest();
//        request.setPageNumber("0");
//        request.setPageSize("10");
//
//        String ssoResponse = "encryptedSsoResponse";
//
//        when(converter.generateHmacSignature(anyString(), eq("sso/token"), eq("POST"))).thenReturn("testHmacSso");
//        when(restUtils.callRestApi(eq(HttpMethod.POST), eq("sso/token"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn(ssoResponse);
//        when(encryptDecryptUtil.decryptionSsoResponse(ssoResponse, "testEncryptionKey".getBytes())).thenThrow(new RuntimeException("Decryption failed"));
//
//        RewardTransactionHistory result = transactionHistoryService.getTransactionHistory(request, httpServletRequest);
//
//        assertTrue(result.getBoostList().isEmpty());
//        assertTrue(result.getCashBackList().isEmpty());
//
//        ArgumentCaptor<HttpHeaders> headersCaptorSso = ArgumentCaptor.forClass(HttpHeaders.class);
//        verify(restUtils, times(1)).callRestApi(eq(HttpMethod.POST), eq("sso/token"), headersCaptorSso.capture(), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR));
//        assertEquals("testClientId", headersCaptorSso.getValue().get(StringConstants.CLIENT_ID).get(0));
//        assertEquals("testHmacSso", headersCaptorSso.getValue().get(StringConstants.SIGN_AUTH).get(0));
//
//        // Ensure statement API is not called if SSO decryption fails
//        verify(restUtils, times(0)).callRestApi(eq(HttpMethod.GET), anyString(), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR));
//        verify(encryptDecryptUtil, times(1)).decryptionSsoResponse(ssoResponse, "testEncryptionKey".getBytes());
//        verify(encryptDecryptUtil, times(0)).encryptionSsoRequest(anyString(), any());
//        verify(encryptDecryptUtil, times(0)).decryptionSsoResponse(any(), any());
//        verify(loggerUtils, times(1)).printLogStatement(eq(LogLevelEnum.INFO), eq("transactionHistoryResponse : {}"), any(RewardTransactionHistory.class));
//    }
//}
