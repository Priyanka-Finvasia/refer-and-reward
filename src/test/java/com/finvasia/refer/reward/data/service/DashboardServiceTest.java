package com.finvasia.refer.reward.data.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.model.rr.RewardTransactionProjection;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.dto.DashboardResponse;
import com.finvasia.refer.reward.data.dto.ReferRewardDashboardResponse;
import com.finvasia.refer.reward.data.dto.RewardListRequest;
import com.finvasia.refer.reward.data.dto.RewardTransactionHistory;
import com.finvasia.refer.reward.data.mockObjects.DashboardMockResponse;
import com.finvasia.refer.reward.data.mockObjects.MockReferAndRewardEventRequest;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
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
class DashboardServiceTest {

    @Mock
    private ReferAndRewardRepository referAndRewardRepository;
    @Mock
    RewardTransactionDetailRepository rewardTransactionDetailRepository;
    @Mock
    private UserProfile userProfile;
    @Mock
    private PropertiesConfig propertiesConfig;
    @Mock
    private LoggerUtils loggerUtils;

    @InjectMocks
    private ReferAndRewardDashboardService dashboardService;

    private MockReferAndRewardEventRequest mockReferAndRewardEventRequest;

    @Mock
    private DateTimeUtils referAndRewardDateTimeUtils;
    private RewardListRequest rewardListRequest;
    private Page<ReferAndReward> referAndRewardsPage;
    private DashboardMockResponse dashboardMockResponse;

    @Mock
    Map<String,Object> referAndRewardData;

    @BeforeEach
    void setUp() {
        rewardListRequest = new RewardListRequest();
        rewardListRequest.setPageNumber("0");
        rewardListRequest.setPageSize("1");
        dashboardMockResponse = new DashboardMockResponse();
        referAndRewardsPage = new PageImpl<>(dashboardMockResponse.getRewardsList(),
                PageRequest.of(0, 10, Sort.by(Direction.DESC, "id")), 1);
        mockReferAndRewardEventRequest = new MockReferAndRewardEventRequest();
    }

    @Test
    void getReferAndRewardListSuccess()
            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        List<ReferAndReward> mockRewards = mockReferAndRewardEventRequest.getRewardList();
        when(userProfile.getMobileNumber()).thenReturn("12*****633");
        when(referAndRewardRepository.findByMobileNumber(anyString())).thenReturn(mockRewards) ;
        when(rewardTransactionDetailRepository.findByRewardInAndIsUnlockRewardStatusTrueAndIsRedeemedTrueAndIsEligibleForRetryFalse(any())).thenReturn(mockReferAndRewardEventRequest.getSummaryList());
        Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("getDashboardSummary",List.class);
        method.setAccessible(true);
        method.invoke(dashboardService,mockRewards);
        DashboardResponse response = dashboardService.getReferAndRewardList(rewardListRequest);
        assertNotNull(response);
    }

    @Test
    void getReferAndRewardListEmptyList()
            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        when(userProfile.getMobileNumber()).thenReturn("123654***4");
        List<ReferAndReward> rewards = List.of(new ReferAndReward(), new ReferAndReward());
        Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("getDashboardSummary",List.class);
        method.setAccessible(true);
        List<ReferAndReward> mockRewards = mockReferAndRewardEventRequest.getRewardList();
        method.invoke(dashboardService,mockRewards);
        DashboardResponse response = dashboardService.getReferAndRewardList(rewardListRequest);

        assertNotNull(response);
        assertTrue(response.getReferRewoardList().isEmpty());

    }
    @Test
    void getRewardTransactionHistorySuccessListWithDateRangeWith() {
        List<ReferAndReward> mockRewards = mockReferAndRewardEventRequest.getRewardList();
        when(userProfile.getMobileNumber()).thenReturn("12*****633");
        when(referAndRewardRepository.findByMobileNumber(anyString())).thenReturn(mockRewards) ;
        try (MockedStatic<DateTimeUtils> mockedDateTimeUtils = mockStatic(DateTimeUtils.class)) {


            mockedDateTimeUtils.when(() -> DateTimeUtils.toStartOfDay(anyString()))
                .thenReturn(new Date());
            mockedDateTimeUtils.when(() -> DateTimeUtils.toEndOfDay(anyString()))
                .thenReturn(new Date());

            List<RewardTransactionProjection> mockTransactions = List.of(
                mockReferAndRewardEventRequest.createMockProjection("CASH_BACK",
                    new BigDecimal("100.00")),
                mockReferAndRewardEventRequest.createMockProjection("BOOST",
                    new BigDecimal("200.00"))
            );
            DashboardResponse response = dashboardService.getReferAndRewardList(rewardListRequest);

            assertNotNull(response);
        }
    }
    @Test
    void updateRewardDetailsIfExpired()
            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        ReferRewardDashboardResponse response = new ReferRewardDashboardResponse();
        RewardTransactionDetail reward = new RewardTransactionDetail();
        reward.setCreatedOn(new Date());
        reward.setExpiryDate(new Date());

        Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("updateRewardExpiryDetails",
                ReferRewardDashboardResponse.class, RewardTransactionDetail.class);
        method.setAccessible(true);
        method.invoke(dashboardService, response, reward);
        assertEquals("0", response.getDayToExpire());
    }

    @Test
    void updateRewardExpiryDetailsExpiredDateIsNotNull()
            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        ReferRewardDashboardResponse response = new ReferRewardDashboardResponse();
        RewardTransactionDetail reward = new RewardTransactionDetail();
        reward.setCreatedOn(new Date());
        reward.setExpiryDate(new Date());
        when(referAndRewardDateTimeUtils.getRemainingDays(any(Date.class), any(Date.class))).thenReturn(5L);
        when(referAndRewardDateTimeUtils.isExpiredRewards(any(Date.class), any(Date.class))).thenReturn(false);

        Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("updateRewardExpiryDetails",
                ReferRewardDashboardResponse.class, RewardTransactionDetail.class);
        method.setAccessible(true);
        method.invoke(dashboardService, response, reward);

        assertFalse(response.isExpired());
        assertEquals("5", response.getDayToExpire());
    }

    @Test
    void updateRewardExpiryDetailsRewardEpireDateIsNull()
            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        ReferRewardDashboardResponse response = new ReferRewardDashboardResponse();
        RewardTransactionDetail reward = new RewardTransactionDetail();
        reward.setCreatedOn(new Date());
        when(referAndRewardDateTimeUtils.getRemainingDays(any(Date.class), isNull()))
                .thenReturn(5L);

        when(referAndRewardDateTimeUtils.isExpiredRewards(any(Date.class), isNull()))
                .thenReturn(false);

        Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("updateRewardExpiryDetails",
            ReferRewardDashboardResponse.class, RewardTransactionDetail.class);
        method.setAccessible(true);
        method.invoke(dashboardService, response, reward);

        assertFalse(response.isExpired());
        assertEquals("5", response.getDayToExpire());
    }
}
