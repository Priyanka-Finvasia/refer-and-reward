package com.finvasia.refer.reward.data.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.dto.BalanceCheckRequest;
import com.finvasia.refer.reward.data.dto.CheckBalanceDataResponse;
import com.finvasia.refer.reward.data.dto.DashboardResponse;
import com.finvasia.refer.reward.data.dto.ReferRewoardDashBoardResponse;
import com.finvasia.refer.reward.data.dto.RewardListRequest;
import com.finvasia.refer.reward.data.mockObjects.DashboardMockResponse;
import com.finvasia.refer.reward.data.model.UserProfile;
import java.util.ArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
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

    @InjectMocks
    private DashbardService dashbardService;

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
        referAndRewardsPage = new PageImpl<>(dashboardMockResponse.getRewardsList(), PageRequest.of(0, 10, Sort.by(Direction.DESC, "id")), 1);

        checkBalanceDataResponse = new CheckBalanceDataResponse();
        checkBalanceDataResponse.setBalance("1000");
        when(userProfile.getMobileNumber()).thenReturn("9876543210");
    }

    @Test
    void getReferAndRewardList_success() {
        when(referAndRewardRepository.findByMobileNumber(anyString(), any(Pageable.class))).thenReturn(referAndRewardsPage);
        when(burnCoinApiService.getBalanceCheck(any(BalanceCheckRequest.class))).thenReturn(checkBalanceDataResponse);
        when(userProfile.getMobileNumber()).thenReturn("7347001585");

        DashboardResponse response = dashbardService.getReferAndRewardList(rewardListRequest);

        assertNotNull(response);
        assertEquals("0", response.getSummary().getBoost());
        assertEquals("0", response.getSummary().getCashback());
        assertFalse(response.getReferRewoardList().isEmpty());
        assertEquals(1, response.getReferRewoardList().size());

        ReferRewoardDashBoardResponse dashBoardResponse = response.getReferRewoardList().get(0);
        assertEquals("1", dashBoardResponse.getReferRewardsId());
        assertEquals("POINTS", dashBoardResponse.getRewardType());
        assertEquals("EVENT", dashBoardResponse.getRewardType());
        assertNotNull(dashBoardResponse.getExpiryDate());
        assertFalse(dashBoardResponse.isExpired());
        assertNotNull(dashBoardResponse.getDayToExipred());
    }

    @Test
    void getReferAndRewardListEmptyList() {
        Page<ReferAndReward> emptyPage = new PageImpl<>(new ArrayList<>(), PageRequest.of(0, 10, Sort.by(Direction.DESC, "id")), 0);
        when(referAndRewardRepository.findByMobileNumber(anyString(), any(Pageable.class))).thenReturn(emptyPage);
        when(burnCoinApiService.getBalanceCheck(any(BalanceCheckRequest.class))).thenReturn(checkBalanceDataResponse);
        when(userProfile.getMobileNumber()).thenReturn("7347001585");

        DashboardResponse response = dashbardService.getReferAndRewardList(rewardListRequest);

        assertNotNull(response);
        assertEquals("0", response.getSummary().getBoost());
        assertEquals("0", response.getSummary().getCashback());
        assertTrue(response.getReferRewoardList().isEmpty());

        verify(referAndRewardRepository, times(1)).findByMobileNumber(anyString(), any(Pageable.class));
        verify(burnCoinApiService, times(1)).getBalanceCheck(any(BalanceCheckRequest.class));
        verify(loggerUtils, times(2)).printLogStatement(any(LogLevelEnum.class), anyString(), any());
    }

    @Test
    void getReferAndRewardListBalanceCheckResponseNull() {
        when(referAndRewardRepository.findByMobileNumber(anyString(), any(Pageable.class))).thenReturn(referAndRewardsPage);
        when(burnCoinApiService.getBalanceCheck(any(BalanceCheckRequest.class))).thenReturn(null);
        when(userProfile.getMobileNumber()).thenReturn("7347001585");

        DashboardResponse response = dashbardService.getReferAndRewardList(rewardListRequest);

        assertNotNull(response);
        assertEquals("0", response.getSummary().getBoost());
        assertEquals("0", response.getSummary().getCashback());
        assertFalse(response.getReferRewoardList().isEmpty());

        verify(referAndRewardRepository, times(1)).findByMobileNumber(anyString(), any(Pageable.class));
        verify(burnCoinApiService, times(1)).getBalanceCheck(any(BalanceCheckRequest.class));
    }
}