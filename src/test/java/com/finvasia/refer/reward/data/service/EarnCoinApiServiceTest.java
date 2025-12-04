package com.finvasia.refer.reward.data.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ExpectationFailedException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.dto.CommonReferAndRewardResponse;
import com.finvasia.refer.reward.data.model.games.EarnCoinApiRequest;
import com.finvasia.refer.reward.data.model.games.EarnCoinApiResponse;
import com.finvasia.refer.reward.data.mockObjects.MockReferAndRewardEventRequest;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import com.google.gson.Gson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EarnCoinApiServiceTest {

    private EarnCoinApiService earnCoinApiService;
    private LoggerUtils loggerUtils;
    private PropertiesConfig propertiesConfig;
    private RandomNumberUtility randomNumberUtility;
    private ReferAndRewardDataService referAndRewardDataService;
    @Mock
    private ReferAndRewardRepository referAndRewardRepository;
    @Mock
    RewardTransactionDetailRepository rewardTransactionDetailRepository;
    
    @Mock
    private Converter converter;
    private ObjectMapper objectMapper;
    @Mock
    Gson gson;
    private MockReferAndRewardEventRequest mockReferAndRewardEventRequest;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        loggerUtils = mock(LoggerUtils.class);
        propertiesConfig = mock(PropertiesConfig.class);
        randomNumberUtility = mock(RandomNumberUtility.class);
        referAndRewardDataService = mock(ReferAndRewardDataService.class);
        mockReferAndRewardEventRequest = new MockReferAndRewardEventRequest();
        objectMapper = new ObjectMapper();
        converter = new Converter(objectMapper, loggerUtils, gson);
        earnCoinApiService = new EarnCoinApiService(loggerUtils, propertiesConfig, randomNumberUtility, referAndRewardDataService, rewardTransactionDetailRepository,
                referAndRewardRepository, converter);
    }

    @Test
    void testEarnCoin_Success() {
        // Arrange
        String mobileNumber = "1234567890";
        int score = 50;
        EarnCoinApiRequest request = new EarnCoinApiRequest();
        request.setMobileNumber(mobileNumber);
        request.setScore(String.valueOf(score));

        CommonReferAndRewardResponse response = new CommonReferAndRewardResponse();
        response.setResponseCode(200);
        response.setMessage("Success");

        when(randomNumberUtility.getRandomNumberGenerate()).thenReturn(String.valueOf(1));
        when(propertiesConfig.getEarnCoinReferAndRewardApiUrl()).thenReturn("http://api.url");
        when(referAndRewardDataService.callVendorApi(any(), any(), any())).thenReturn(response);

        Optional<ReferAndReward> referAndRewardOptional = Optional.of(mockReferAndRewardEventRequest.getReferAndReward());
        when(referAndRewardRepository.findByEventTypeAndMobileNumber(anyString(), anyString())).thenReturn(referAndRewardOptional);
        EarnCoinApiResponse apiResponse = earnCoinApiService.earnCoin(request);

        // Assert
        assertEquals("Success", apiResponse.getMessage());
        verify(loggerUtils).printLogStatement(eq(LogLevelEnum.INFO), anyString(), eq(mobileNumber), eq(response));
    }

    @Test
    void testEarnCoin_Failure() {
        // Arrange
        String mobileNumber = "1234567890";
        int score = 50;
        EarnCoinApiRequest request = new EarnCoinApiRequest();
        request.setMobileNumber(mobileNumber);
        request.setScore(String.valueOf(score));

        CommonReferAndRewardResponse response = new CommonReferAndRewardResponse();
        response.setResponseCode(500);
        response.setPayload(null);

        when(randomNumberUtility.getRandomNumberGenerate()).thenReturn(String.valueOf(1));
        when(propertiesConfig.getEarnCoinReferAndRewardApiUrl()).thenReturn("http://api.url");
        when(referAndRewardDataService.callVendorApi(any(), any(), any())).thenReturn(response);

        // Act & Assert
        Exception exception = assertThrows(ExpectationFailedException.class, () -> earnCoinApiService.earnCoin(request));
        assertEquals("Something went wrong, please try again later", exception.getMessage());
        verify(loggerUtils).printLogStatement(eq(LogLevelEnum.ERROR), anyString(), eq(mobileNumber), anyString());
    }

    @Test
    void testCalculateScoreWithRewards() {

        int score = 50;

        int result = converter.calculateScoreWithRewards(score);

        assertEquals(75, result); // 50 + (50 * 50 / 100)
    }

    @Test
    void testGetExtraRewardPercentage() {
        assertEquals(10, converter.getExtraRewardPercentage(5));
        assertEquals(20, converter.getExtraRewardPercentage(15));
        assertEquals(30, converter.getExtraRewardPercentage(25));
        assertEquals(40, converter.getExtraRewardPercentage(35));
        assertEquals(50, converter.getExtraRewardPercentage(45));
        assertEquals(60, converter.getExtraRewardPercentage(55));
        assertEquals(70, converter.getExtraRewardPercentage(65));
        assertEquals(80, converter.getExtraRewardPercentage(75));
        assertEquals(90, converter.getExtraRewardPercentage(85));
        assertEquals(100, converter.getExtraRewardPercentage(95));
        assertEquals(0, converter.getExtraRewardPercentage(101));
    }
}
