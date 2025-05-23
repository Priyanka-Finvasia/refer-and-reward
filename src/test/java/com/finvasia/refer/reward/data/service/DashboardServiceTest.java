//package com.finvasia.refer.reward.data.service;
//
//import static org.junit.jupiter.api.Assertions.assertEquals;
//import static org.junit.jupiter.api.Assertions.assertFalse;
//import static org.junit.jupiter.api.Assertions.assertNotNull;
//import static org.junit.jupiter.api.Assertions.assertTrue;
//import static org.mockito.ArgumentMatchers.isNull;
//import static org.mockito.Mockito.any;
//import static org.mockito.Mockito.anyString;
//import static org.mockito.Mockito.times;
//import static org.mockito.Mockito.verify;
//import static org.mockito.Mockito.when;
//
//import com.finvasia.common.logging.LoggerUtils;
//import com.finvasia.nbdb.entity.ReferAndReward;
//import com.finvasia.nbdb.repository.ReferAndRewardRepository;
//import com.finvasia.refer.reward.data.config.PropertiesConfig;
//import com.finvasia.refer.reward.data.dto.DashboardResponse;
//import com.finvasia.refer.reward.data.dto.ReferRewardDashboardResponse;
//import com.finvasia.refer.reward.data.dto.RewardListRequest;
//import com.finvasia.refer.reward.data.mockObjects.DashboardMockResponse;
//import com.finvasia.refer.reward.data.model.UserProfile;
//import com.finvasia.refer.reward.data.util.DateTimeUtils;
//
//import java.lang.reflect.InvocationTargetException;
//import java.lang.reflect.Method;
//import java.util.ArrayList;
//import java.util.Date;
//import java.util.Map;
//
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.InjectMocks;
//import org.mockito.Mock;
//import org.mockito.junit.jupiter.MockitoExtension;
//import org.springframework.data.domain.Page;
//import org.springframework.data.domain.PageImpl;
//import org.springframework.data.domain.PageRequest;
//import org.springframework.data.domain.Pageable;
//import org.springframework.data.domain.Sort;
//import org.springframework.data.domain.Sort.Direction;
//
//@ExtendWith(MockitoExtension.class)
//class DashboardServiceTest {
//
//    @Mock
//    private ReferAndRewardRepository referAndRewardRepository;
//
//    @Mock
//    private UserProfile userProfile;
//    @Mock
//    private PropertiesConfig propertiesConfig;
//    @Mock
//    private LoggerUtils loggerUtils;
//
//    @InjectMocks
//    private ReferAndRewardDashboardService dashboardService;
//
//    @Mock
//    private DateTimeUtils referAndRewardDateTimeUtils;
//    private RewardListRequest rewardListRequest;
//    private Page<ReferAndReward> referAndRewardsPage;
//    private DashboardMockResponse dashboardMockResponse;
//
//    @Mock
//    Map<String,Object> referAndRewardData;
//
//    @BeforeEach
//    void setUp() {
//        rewardListRequest = new RewardListRequest();
//        rewardListRequest.setPageNumber("1");
//        rewardListRequest.setPageSize("10");
//        dashboardMockResponse = new DashboardMockResponse();
//        referAndRewardsPage = new PageImpl<>(dashboardMockResponse.getRewardsList(),
//                PageRequest.of(0, 10, Sort.by(Direction.DESC, "id")), 1);
//    }
//
//    @Test
//    void getReferAndRewardListSuccess()
//            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
//        when(referAndRewardRepository.findByMobileNumber(anyString(),
//                any(Pageable.class))).thenReturn(referAndRewardsPage);
//        when(userProfile.getMobileNumber()).thenReturn("7347001585");
//        Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("getDashboardSummary");
//        method.setAccessible(true);
//        method.invoke(dashboardService);
//        DashboardResponse response = dashboardService.getReferAndRewardList(rewardListRequest);
//        assertNotNull(response);
//        assertFalse(response.getReferRewoardList().isEmpty());
//        assertEquals(1, response.getReferRewoardList().size());
//    }
//
//    @Test
//    void getReferAndRewardListEmptyList()
//            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
//        Page<ReferAndReward> emptyPage = new PageImpl<>(new ArrayList<>(),
//                PageRequest.of(0, 10, Sort.by(Direction.DESC, "id")), 0);
//        when(referAndRewardRepository.findByMobileNumber(anyString(), any(Pageable.class))).thenReturn(emptyPage);
//        when(userProfile.getMobileNumber()).thenReturn("7347001585");
//        Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("getDashboardSummary");
//        method.setAccessible(true);
//        method.invoke(dashboardService);
//        DashboardResponse response = dashboardService.getReferAndRewardList(rewardListRequest);
//
//        assertNotNull(response);
//        assertTrue(response.getReferRewoardList().isEmpty());
//        verify(referAndRewardRepository, times(1)).findByMobileNumber(anyString(),
//                any(Pageable.class));
//    }
//
//    @Test
//    void updateRewardDetailsIfExpired()
//            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
//        ReferRewardDashboardResponse response = new ReferRewardDashboardResponse();
//        ReferAndReward reward = new ReferAndReward();
//        reward.setExpiryDate(new Date(System.currentTimeMillis() - 86400000));
//        Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("updateRewardExpiryDetails",
//                ReferRewardDashboardResponse.class, ReferAndReward.class);
//        method.setAccessible(true);
//        method.invoke(dashboardService, response, reward);
//        assertEquals("0", response.getDayToExpire());
//    }
//
//    @Test
//    void updateRewardExpiryDetailsExpiredDateIsNotNull()
//            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
//        ReferRewardDashboardResponse response = new ReferRewardDashboardResponse();
//        ReferAndReward reward = new ReferAndReward();
//        reward.setExpiryDate(new Date(System.currentTimeMillis() + 86400000));
//        when(referAndRewardDateTimeUtils.getRemainingDays(any(Date.class), any(Date.class))).thenReturn(5L);
//        when(referAndRewardDateTimeUtils.isExpiredRewards(any(Date.class), any(Date.class))).thenReturn(false);
//
//        Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("updateRewardExpiryDetails",
//                ReferRewardDashboardResponse.class, ReferAndReward.class);
//        method.setAccessible(true);
//        method.invoke(dashboardService, response, reward);
//
//        assertFalse(response.isExpired());
//        assertEquals("5", response.getDayToExpire());
//    }
//
//    @Test
//    void updateRewardExpiryDetailsRewardEpireDateIsNull()
//            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
//        ReferRewardDashboardResponse response = new ReferRewardDashboardResponse();
//        ReferAndReward reward = new ReferAndReward();
//        reward.setCreatedOn(new Date());
//        when(referAndRewardDateTimeUtils.getRemainingDays(any(Date.class), isNull()))
//                .thenReturn(5L);
//
//        when(referAndRewardDateTimeUtils.isExpiredRewards(any(Date.class), isNull()))
//                .thenReturn(false);
//
//        Method method = ReferAndRewardDashboardService.class.getDeclaredMethod("updateRewardExpiryDetails",
//                ReferRewardDashboardResponse.class, ReferAndReward.class);
//        method.setAccessible(true);
//        method.invoke(dashboardService, response, reward);
//
//        assertFalse(response.isExpired());
//        assertEquals("5", response.getDayToExpire());
//    }
//}
