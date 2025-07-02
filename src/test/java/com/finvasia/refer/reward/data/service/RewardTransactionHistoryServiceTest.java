package com.finvasia.refer.reward.data.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.model.rr.RewardTransactionProjection;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.dto.RewardTransactionHistory;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import com.finvasia.refer.reward.data.mockObjects.MockReferAndRewardEventRequest;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class RewardTransactionHistoryServiceTest {

    @Mock
    private LoggerUtils loggerUtils;

    @Mock
    private UserProfile userProfile;

    @Mock
    private RewardTransactionDetailRepository rewardTransactionDetailRepository;

    @Mock
    private ReferAndRewardRepository referAndRewardRepository;

    @InjectMocks
    private RewardTransactionHistoryService rewardTransactionHistoryService;
    private MockReferAndRewardEventRequest rewardEventRequest;


    @BeforeEach
    void setUp() {

        rewardEventRequest = new MockReferAndRewardEventRequest();
    }
    @Test
    void TestRewardTransactionHistoryWhenNoDateRangeAndNoPagination() {
        String mobileNumber = "123654789";
        when(userProfile.getMobileNumber()).thenReturn(mobileNumber);
        List<ReferAndReward> rewards = List.of(new ReferAndReward(), new ReferAndReward());
        when(referAndRewardRepository.findByMobileNumber(mobileNumber)).thenReturn(rewards);
        List<RewardTransactionProjection> mockTransactions = List.of(
            rewardEventRequest.createMockProjection("CASH_BACK", new BigDecimal("100.00")),
            rewardEventRequest.createMockProjection("BOOST", new BigDecimal("200.00"))
        );
        Pageable pageable = PageRequest.of(0, 10, Sort.by("id").descending());
        when(rewardTransactionDetailRepository.findByRewardInAndIsUnlockRewardStatusTrueAndIsRedeemedTrue(eq(rewards), eq(pageable)))
            .thenReturn(mockTransactions);

        TransactionHistoryRequest request = rewardEventRequest.getTransactionHistoryRequest();
        RewardTransactionHistory result = rewardTransactionHistoryService.getRewardTransactionHistory(request);
        assertNotNull(result);
        assertEquals(2, result.getBoostList().size());
        verify(referAndRewardRepository, times(1)).findByMobileNumber(mobileNumber);
        verify(rewardTransactionDetailRepository, times(1)).findByRewardInAndIsUnlockRewardStatusTrueAndIsRedeemedTrue(eq(rewards), eq(pageable));
    }

    @Test
    void getRewardTransactionHistorySuccessWithDateRangeWithPagination() {
        List<ReferAndReward> mockRewards = rewardEventRequest.getRewardList();
        when(userProfile.getMobileNumber()).thenReturn("12*****633");
        when(referAndRewardRepository.findByMobileNumber(anyString())).thenReturn(mockRewards);

        try (MockedStatic<DateTimeUtils> mockedDateTimeUtils = mockStatic(DateTimeUtils.class)) {
            mockedDateTimeUtils.when(() -> DateTimeUtils.toStartOfDay(anyString())).thenReturn(new Date());
            mockedDateTimeUtils.when(() -> DateTimeUtils.toEndOfDay(anyString())).thenReturn(new Date());

            List<RewardTransactionProjection> mockTransactions = List.of(
                rewardEventRequest.createMockProjection("CASH_BACK", new BigDecimal("100.00")),
                rewardEventRequest.createMockProjection("BOOST", new BigDecimal("200.00"))
            );

            when(rewardTransactionDetailRepository.findByRewardInAndIsUnlockRewardStatusTrueAndIsRedeemedTrueAndCreatedOnGreaterThanEqualAndCreatedOnLessThanEqual( anyList(), any(Date.class), any(Date.class), any(Pageable.class))).thenReturn(mockTransactions);
          TransactionHistoryRequest transactionHistoryRequest =  rewardEventRequest.getTransactionHistoryRequest();
            transactionHistoryRequest.setStartDate("2025-05-23");
            transactionHistoryRequest.setEndDate("2025-05-23");
            RewardTransactionHistory result = rewardTransactionHistoryService.getRewardTransactionHistory(transactionHistoryRequest);

            assertNotNull(result);
            assertEquals(0, result.getCashBackList().size());
            assertEquals(2, result.getBoostList().size());

            verify(referAndRewardRepository, times(1)).findByMobileNumber(anyString());
            verify(rewardTransactionDetailRepository, times(1))
                .findByRewardInAndIsUnlockRewardStatusTrueAndIsRedeemedTrueAndCreatedOnGreaterThanEqualAndCreatedOnLessThanEqual(
                    anyList(), any(Date.class), any(Date.class), any(Pageable.class));
        }
    }
    @Test
    void getRewardTransactionHistoryNoRewardsFound() {
        when(userProfile.getMobileNumber()).thenReturn("12*****633");
        when(referAndRewardRepository.findByMobileNumber(anyString())).thenReturn(Collections.emptyList());
        RewardTransactionHistory result = rewardTransactionHistoryService.getRewardTransactionHistory(rewardEventRequest.getTransactionHistoryRequest());
        assertNotNull(result);
        assertEquals(0, result.getBoostList().size());
        assertEquals(0, result.getCashBackList().size());
        verify(referAndRewardRepository, times(1)).findByMobileNumber(anyString());
        verify(rewardTransactionDetailRepository, times(0)).findByRewardInAndIsUnlockRewardStatusTrueAndIsRedeemedTrue(anyList(), any(Pageable.class));
    }

    @Test
    void getRewardTransactionHistoryEmptyTransactionDetails() {
      

        List<ReferAndReward> mockRewards = rewardEventRequest.getRewardList();
        when(userProfile.getMobileNumber()).thenReturn("12*****633");
        when(referAndRewardRepository.findByMobileNumber(anyString())).thenReturn(mockRewards);
        when(rewardTransactionDetailRepository.findByRewardInAndIsUnlockRewardStatusTrueAndIsRedeemedTrue(anyList(), any(Pageable.class))).thenReturn(Collections.emptyList());
       
        RewardTransactionHistory result = rewardTransactionHistoryService.getRewardTransactionHistory(rewardEventRequest.getTransactionHistoryRequest());
         assertNotNull(result);
        assertEquals(0, result.getBoostList().size());
        assertEquals(0, result.getCashBackList().size());

        verify(referAndRewardRepository, times(1)).findByMobileNumber(anyString());
        verify(rewardTransactionDetailRepository, times(1)).findByRewardInAndIsUnlockRewardStatusTrueAndIsRedeemedTrue(anyList(), any(Pageable.class));
    }

    @Test
    void getRewardTransactionHistoryInvalidPageSize() {
      
        TransactionHistoryRequest request = new TransactionHistoryRequest();
        request.setPageNumber("0");
        request.setPageSize("abc"); 
        ValidationException exception = assertThrows(ValidationException.class, () ->
            rewardTransactionHistoryService.getRewardTransactionHistory(request));
        assertEquals("Invalid page size: should be numeric", exception.getMessage());
    }

    @Test
    void getRewardTransactionHistory_invalidPageNumber() {
      
        TransactionHistoryRequest request = new TransactionHistoryRequest();
        request.setPageNumber("xyz"); 
        request.setPageSize("10");
        ValidationException exception = assertThrows(ValidationException.class, () -> rewardTransactionHistoryService.getRewardTransactionHistory(request)
        );
        assertEquals("Invalid page number: should be numeric", exception.getMessage());
    }

    @Test
    void getRewardTransactionHistory_missingPageSize() {
      
        TransactionHistoryRequest request = new TransactionHistoryRequest();
        request.setPageNumber("0");
        request.setPageSize(null); 

      
        ValidationException exception = assertThrows(ValidationException.class, () ->
            rewardTransactionHistoryService.getRewardTransactionHistory(request)
        );
        assertEquals("Invalid page size: should be numeric", exception.getMessage());
    }

    @Test
    void getRewardTransactionHistory_missingPageNumber() {
      
        TransactionHistoryRequest request = new TransactionHistoryRequest();
        request.setPageNumber(null); 
        request.setPageSize("10");
        ValidationException exception = assertThrows(ValidationException.class, () ->
            rewardTransactionHistoryService.getRewardTransactionHistory(request)
        );
        assertEquals("Invalid page number: should be numeric", exception.getMessage());
    }

    @Test
    void getRewardTransactionHistoryInvalidStartDate() {

        TransactionHistoryRequest request = rewardEventRequest.getTransactionHistoryRequest();
        request.setStartDate("invalid-date");
        try (MockedStatic<DateTimeUtils> mockedDateTimeUtils = mockStatic(DateTimeUtils.class)) {
            mockedDateTimeUtils.when(() -> DateTimeUtils.isDateValid("invalid-date"))
                .thenThrow(new ValidationException("Invalid date format for End Date"));

            ValidationException exception = assertThrows(ValidationException.class, () ->
                rewardTransactionHistoryService.getRewardTransactionHistory(request)
            );
            assertEquals("Invalid date format for End Date", exception.getMessage());
        }
    }

    @Test
    void getRewardTransactionHistory_invalidEndDate() {
      
        TransactionHistoryRequest request = rewardEventRequest.getTransactionHistoryRequest();
        request.setStartDate("2024-01-01");
        request.setEndDate("invalid-date");
        try (MockedStatic<DateTimeUtils> mockedDateTimeUtils = mockStatic(DateTimeUtils.class)) {
            mockedDateTimeUtils.when(() -> DateTimeUtils.isDateValid("invalid-date"))
                .thenThrow(new ValidationException("Invalid date format for End Date"));
            ValidationException exception = assertThrows(ValidationException.class, () ->
                rewardTransactionHistoryService.getRewardTransactionHistory(request)
            );
            assertEquals("Invalid date format for End Date", exception.getMessage());
        }
    }
}