package com.finvasia.refer.reward.data.service;

import static com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.dto.RewardTransactionHistory;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import com.finvasia.refer.reward.data.dto.TransactionHistoryResponse;
import com.finvasia.refer.reward.data.mockObjects.TransactionHistoryMockResponse;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.google.gson.Gson;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;

class RewardTransactionHistoryServiceImplTest {

    private EncryptDecryptUtil encryptDecryptUtil;
    private PropertiesConfig propertiesConfig;
    private LoggerUtils loggerUtils;
    private RestUtils restUtils;
    private Gson gson;
    private UserProfile userProfile;
    private RewardTransactionHistoryService rewardTransactionHistoryService;
    private HttpServletRequest httpServletRequest;
    private TransactionHistoryMockResponse transactionHistoryResponseMock;
    private HmacSignatureService hmacSignatureService;
    private Converter converterUtil;
    private ObjectMapper objectMapper;
    @Mock
    private RewardTransactionDetailRepository rewardTransactionDetailRepository;
    @Mock
    private ReferAndRewardRepository referAndRewardRepository;
    @BeforeEach
    void setUp() {
        encryptDecryptUtil = mock(EncryptDecryptUtil.class);
        propertiesConfig = mock(PropertiesConfig.class);
        loggerUtils = mock(LoggerUtils.class);
        restUtils = mock(RestUtils.class);
        gson = mock(Gson.class);
        userProfile = mock(UserProfile.class);
        objectMapper = mock(ObjectMapper.class);
        httpServletRequest = mock(HttpServletRequest.class);
        converterUtil = new Converter(objectMapper, loggerUtils, gson);

        rewardTransactionHistoryService = new RewardTransactionHistoryService(loggerUtils,
            userProfile, rewardTransactionDetailRepository, referAndRewardRepository);

        when(propertiesConfig.getSsoAccessTokenApiUrl()).thenReturn("sso/token");
        when(propertiesConfig.getSsoTokenClientId()).thenReturn("testClientId");
        when(propertiesConfig.getSsoResponseEncryptionKey()).thenReturn("testEncryptionKey");
        when(propertiesConfig.getStatementApiUrl()).thenReturn("statement/user/{userId}");
        when(userProfile.getMobileNumber()).thenReturn("9876543210");
        when(converterUtil.getUserIpAddress(httpServletRequest)).thenReturn("127.0.0.1");
        transactionHistoryResponseMock = new TransactionHistoryMockResponse();
    }

    @Test
    void getTransactionHistorySuccessWithStatements() {
        TransactionHistoryRequest request = transactionHistoryResponseMock.getTransactionRequest();
        when(restUtils.callRestApi(eq(HttpMethod.POST), eq("sso/token"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn("encryptedSsoResponse");
        when(encryptDecryptUtil.decryptAESGCM("encryptedSsoResponse", "testEncryptionKey".getBytes())).thenReturn(transactionHistoryResponseMock.getMockAccessTokenJsonString());
        when(converterUtil.convertStringToJson(transactionHistoryResponseMock.getMockAccessTokenJsonString())).thenReturn(transactionHistoryResponseMock.getSsoResponseMap());
        when(encryptDecryptUtil.encryptAESGCM(anyString(), eq("testEncryptionKey".getBytes()))).thenReturn("encryptedRequest");
        when(restUtils.callRestApi(eq(HttpMethod.GET), eq("statement/user/9876543210?offset"), any(HttpHeaders.class), any(HttpEntity.class), eq(INTERNAL_SERVICE_ERROR))).thenReturn("encryptedStatementResponse");
        when(encryptDecryptUtil.decryptAESGCM("encryptedStatementResponse", "testEncryptionKey".getBytes())).thenReturn(transactionHistoryResponseMock.getDecryptedResponse());
        when(gson.fromJson(transactionHistoryResponseMock.getDecryptedResponse(), TransactionHistoryResponse.class)).thenReturn(transactionHistoryResponseMock.transactionHistoryResponse());

        RewardTransactionHistory result = rewardTransactionHistoryService.getRewardTransactionHistory(request);

        assertEquals(0, result.getBoostList().size());

        assertTrue(result.getCashBackList().isEmpty());
    }
}

