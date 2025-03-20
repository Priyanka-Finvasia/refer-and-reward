package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ExpectationFailedException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.dto.CommonReferAndRewardResponse;
import com.finvasia.refer.reward.data.dto.EarnCoinApiRequest;
import com.finvasia.refer.reward.data.dto.EarnCoinApiResponse;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EarnCoinApiServiceTest {

    private EarnCoinApiService earnCoinApiService;
    private LoggerUtils loggerUtils;
    private PropertiesConfig propertiesConfig;
    private RandomNumberUtility randomNumberUtility;
    private ReferAndRewardDataService referAndRewardDataService;

    @BeforeEach
    void setUp() {
        loggerUtils = mock(LoggerUtils.class);
        propertiesConfig = mock(PropertiesConfig.class);
        randomNumberUtility = mock(RandomNumberUtility.class);
        referAndRewardDataService = mock(ReferAndRewardDataService.class);
        earnCoinApiService = new EarnCoinApiService(loggerUtils, propertiesConfig, randomNumberUtility, referAndRewardDataService);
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
        when(referAndRewardDataService.makeApiCall(any(), any(), any())).thenReturn(response);

        // Act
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
        when(referAndRewardDataService.makeApiCall(any(), any(), any())).thenReturn(response);

        // Act & Assert
        Exception exception = assertThrows(ExpectationFailedException.class, () -> earnCoinApiService.earnCoin(request));
        assertEquals("Something went wrong, please try again later", exception.getMessage());
        verify(loggerUtils).printLogStatement(eq(LogLevelEnum.ERROR), anyString(), eq(mobileNumber), anyString());
    }

    @Test
    void testCalculateScoreWithRewards() {

        int score = 50;

        int result = earnCoinApiService.calculateScoreWithRewards(score);

        assertEquals(75, result); // 50 + (50 * 50 / 100)
    }

    @Test
    void testGetExtraRewardPercentage() {
        // Act & Assert
        assertEquals(10, earnCoinApiService.getExtraRewardPercentage(5));
        assertEquals(20, earnCoinApiService.getExtraRewardPercentage(15));
        assertEquals(30, earnCoinApiService.getExtraRewardPercentage(25));
        assertEquals(40, earnCoinApiService.getExtraRewardPercentage(35));
        assertEquals(50, earnCoinApiService.getExtraRewardPercentage(45));
        assertEquals(60, earnCoinApiService.getExtraRewardPercentage(55));
        assertEquals(70, earnCoinApiService.getExtraRewardPercentage(65));
        assertEquals(80, earnCoinApiService.getExtraRewardPercentage(75));
        assertEquals(90, earnCoinApiService.getExtraRewardPercentage(85));
        assertEquals(100, earnCoinApiService.getExtraRewardPercentage(95));
        assertEquals(0, earnCoinApiService.getExtraRewardPercentage(101));
    }
}
