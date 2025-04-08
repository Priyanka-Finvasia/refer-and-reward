package com.finvasia.refer.reward.data.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.dto.CheckBalanceDataResponse;
import com.finvasia.refer.reward.data.dto.DashboardResponse;
import com.finvasia.refer.reward.data.dto.ReferRewoardDashBoardResponse;
import com.finvasia.refer.reward.data.dto.RewardListRequest;
import com.finvasia.refer.reward.data.mockObjects.DashboardMockResponse;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Date;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;

@ExtendWith(MockitoExtension.class)
class DashbardServiceTest {

    @Mock
    private ReferAndRewardRepository referAndRewardRepository;

    @Mock
    private UserProfile userProfile;

    @Mock
    private LoggerUtils loggerUtils;

    @Mock
    private BurnCoinApiService burnCoinApiService;

    @Mock
    private PropertiesConfig propertiesConfig;

    @InjectMocks
    private ReferAndRewardDashboardService dashbardService;

    private RewardListRequest rewardListRequest;
    private Page<ReferAndReward> referAndRewardsPage;
    private CheckBalanceDataResponse checkBalanceDataResponse;
    private DashboardMockResponse dashboardMockResponse;

    @BeforeEach
    void setUp() {
        rewardListRequest = new RewardListRequest();
        rewardListRequest.setPageNumber(1);
        rewardListRequest.setPageSize(10);
        dashboardMockResponse = new DashboardMockResponse();
        referAndRewardsPage = new PageImpl<>(dashboardMockResponse.getRewardsList(),
            PageRequest.of(0, 10, Sort.by(Direction.DESC, "id")), 1);

        checkBalanceDataResponse = new CheckBalanceDataResponse();
        checkBalanceDataResponse.setBalance("1000");
    }

    @Test
    void getReferAndRewardListSuccess()
        throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        when(referAndRewardRepository.findByMobileNumber(anyString(),
            any(Pageable.class))).thenReturn(referAndRewardsPage);
        when(userProfile.getMobileNumber()).thenReturn("7347001585");
        Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("getDashboardSummay");
        method.setAccessible(true);
        method.invoke(dashbardService);
        DashboardResponse response = dashbardService.getReferAndRewardList(rewardListRequest);
        assertNotNull(response);
        assertFalse(response.getReferRewoardList().isEmpty());
        assertEquals(1, response.getReferRewoardList().size());
    }

    @Test
    void getReferAndRewardListEmptyList()
        throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        Page<ReferAndReward> emptyPage = new PageImpl<>(new ArrayList<>(),
            PageRequest.of(0, 10, Sort.by(Direction.DESC, "id")), 0);
        when(referAndRewardRepository.findByMobileNumber(anyString(), any(Pageable.class))).thenReturn(emptyPage);
        when(userProfile.getMobileNumber()).thenReturn("7347001585");
        Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("getDashboardSummay");
        method.setAccessible(true);
        method.invoke(dashbardService);
        DashboardResponse response = dashbardService.getReferAndRewardList(rewardListRequest);

        assertNotNull(response);
        assertTrue(response.getReferRewoardList().isEmpty());
        verify(referAndRewardRepository, times(1)).findByMobileNumber(anyString(),
            any(Pageable.class));
    }

    @Test
    void updateRewardDetailsIfExpired()
        throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        ReferRewoardDashBoardResponse response = new ReferRewoardDashBoardResponse();
        ReferAndReward reward = new ReferAndReward();
        reward.setExpiryDate(new Date(System.currentTimeMillis() - 86400000));
        when(propertiesConfig.getRewardsExpiredMaxDay()).thenReturn("10");
        Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("updateRewardExpiryDetails",ReferRewoardDashBoardResponse.class, ReferAndReward.class);
        method.setAccessible(true);
        method.invoke(dashbardService, response, reward);
        assertTrue(response.isExpired());
        assertEquals("0", response.getDayToExipred());
    }

    @Test
    void updateRewardExpiryDetailsExpiredDateIsNotNull()
        throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        ReferRewoardDashBoardResponse response = new ReferRewoardDashBoardResponse();
        ReferAndReward reward = new ReferAndReward();
        reward.setExpiryDate(new Date(System.currentTimeMillis() + 86400000));
        when(propertiesConfig.getRewardsExpiredMaxDay()).thenReturn("10");

        try (MockedStatic<DateTimeUtils> mockedStatic = mockStatic(DateTimeUtils.class)) {
            mockedStatic.when(() -> DateTimeUtils.getRemainingDays(any(Date.class), any(Date.class))) .thenReturn(5L);
            mockedStatic.when(() -> DateTimeUtils.isExpiredRewards(any(Date.class), any(Date.class))).thenReturn(false);

            Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("updateRewardExpiryDetails",
                ReferRewoardDashBoardResponse.class, ReferAndReward.class);
            method.setAccessible(true);
            method.invoke(dashbardService, response, reward);

            assertFalse(response.isExpired());
            assertEquals("5", response.getDayToExipred());
        }
    }

    @Test
    void updateRewardExpiryDetailsRewardEpireDateIsNull()
        throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        ReferRewoardDashBoardResponse response = new ReferRewoardDashBoardResponse();
        ReferAndReward reward = new ReferAndReward();
        reward.setCreatedOn(new Date());

        when(propertiesConfig.getRewardsExpiredMaxDay()).thenReturn("10");

        try (MockedStatic<DateTimeUtils> mockedStatic = mockStatic(DateTimeUtils.class)) {
            Date fakeExpiryDate = new Date(System.currentTimeMillis() + 86400000);
            mockedStatic.when(() -> DateTimeUtils.getExpireDateIfNull(any(Date.class), any(LoggerUtils.class))).thenReturn(fakeExpiryDate);
            mockedStatic.when(() -> DateTimeUtils.getRemainingDays(any(Date.class), any(Date.class))).thenReturn(5L);
            mockedStatic.when(() -> DateTimeUtils.isExpiredRewards(any(Date.class), any(Date.class))).thenReturn(false);

            Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("updateRewardExpiryDetails",
                ReferRewoardDashBoardResponse.class, ReferAndReward.class);
            method.setAccessible(true);
            method.invoke(dashbardService, response, reward);

            assertFalse(response.isExpired());
            assertEquals("5", response.getDayToExipred());
        }
    }
}