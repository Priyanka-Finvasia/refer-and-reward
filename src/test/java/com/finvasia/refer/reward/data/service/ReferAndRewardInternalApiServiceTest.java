package com.finvasia.refer.reward.data.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;
import com.finvasia.refer.reward.data.mockObjects.MockReferAndRewardEventRequest;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

class ReferAndRewardInternalApiServiceTest {

    @Mock
    private PropertiesConfig propertiesConfig;

    @Mock
    private ReferAndRewardRepository referAndRewardRepository;

    @Mock
    private LoggerUtils loggerUtils;

    @InjectMocks
    private ReferAndRewardInternalApiService referAndRewardInternalApiService;
    private MockReferAndRewardEventRequest mockRefeAndRewardEventRequest;
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        mockRefeAndRewardEventRequest = new MockReferAndRewardEventRequest();
    }

    @Test
    void checkRewardEligibilityBbpsEligibleBySubTypeAndAmount() {
        RewardEventRequest rewardEventRequest = mockRefeAndRewardEventRequest.getRewardEventRequest();
        rewardEventRequest.setTransactionAmount(5000.00);
        when(propertiesConfig.getEventType()).thenReturn(List.of("BILL_PAYMENT"));
        when(propertiesConfig.getReferAndRewardBillPaymentCategoryType()).thenReturn(Set.of("INSURANCE"));
        when(propertiesConfig.getRewardBillPaymentInsuranceAmountCritea()).thenReturn("400.0");

        RewardEventResponse response = referAndRewardInternalApiService.checkRewardEligibility(rewardEventRequest);

        assertTrue(response.isRewardEligible());
        verify(loggerUtils, times(2)).printLogStatement(any(), anyString(), any());
        verifyNoMoreInteractions(referAndRewardRepository);
    }

    @Test
    void checkRewardEligibilityBBPIneligibleBySubTypeAmountNotMet() {
        RewardEventRequest rewardEventRequest = mockRefeAndRewardEventRequest.getRewardEventRequest();
        rewardEventRequest.setTransactionAmount(300.00);
        when(propertiesConfig.getEventType()).thenReturn(List.of("BILL_PAYMENT"));
        when(propertiesConfig.getReferAndRewardBillPaymentCategoryType()).thenReturn(Set.of("INSURANCE"));
        when(propertiesConfig.getRewardBillPaymentInsuranceAmountCritea()).thenReturn("400.0");

        RewardEventResponse response = referAndRewardInternalApiService.checkRewardEligibility(rewardEventRequest);

        assertFalse(response.isRewardEligible());
        verify(loggerUtils, times(2)).printLogStatement(any(), anyString(), any());
        verifyNoMoreInteractions(referAndRewardRepository);
    }

    @Test
    void checkRewardEligibilityBbpsEligibleByTransactionCount() {
        RewardEventRequest rewardEventRequest = mockRefeAndRewardEventRequest.getRewardEventRequest();
        rewardEventRequest.setTransactionSubType("ELECTRICITY");
        rewardEventRequest.setTransactionAmount(200.0);

        when(propertiesConfig.getEventType()).thenReturn(List.of("BILL_PAYMENT"));
        when(propertiesConfig.getReferAndRewardBillPaymentCategoryType()).thenReturn(Set.of("GAS")); // Different subtype
        when(referAndRewardRepository.getTotalNumberOfTransactionByEventTypeAndTransactionTypeAndMobileNumber(
            "BILL_PAYMENT", StringConstants.BBPS_TRANSACTION_TYPE, "9876543210")).thenReturn(2);
        when(propertiesConfig.getReferAndRewardBillPaymentTransactionCriteria()).thenReturn(Set.of("3"));

        RewardEventResponse response = referAndRewardInternalApiService.checkRewardEligibility(rewardEventRequest);

        assertTrue(response.isRewardEligible());

        verify(referAndRewardRepository, times(1)).getTotalNumberOfTransactionByEventTypeAndTransactionTypeAndMobileNumber(
            "BILL_PAYMENT", StringConstants.BBPS_TRANSACTION_TYPE, "9876543210");
    }

    @Test
    void checkRewardEligibilityBbpsIneligibleByTransactionCountNotMet() {
        RewardEventRequest rewardEventRequest = mockRefeAndRewardEventRequest.getRewardEventRequest();
        rewardEventRequest.setTransactionSubType("ELECTRICITY");
        rewardEventRequest.setTransactionAmount(200.0);

        when(propertiesConfig.getEventType()).thenReturn(List.of("BILL_PAYMENT"));
        when(propertiesConfig.getReferAndRewardBillPaymentCategoryType()).thenReturn(Set.of("GAS")); // Different subtype
        when(referAndRewardRepository.getTotalNumberOfTransactionByEventTypeAndTransactionTypeAndMobileNumber(
            "BILL_PAYMENT", StringConstants.BBPS_TRANSACTION_TYPE, "9876543210")).thenReturn(1);
        when(propertiesConfig.getReferAndRewardBillPaymentTransactionCriteria()).thenReturn(Set.of("3"));

        RewardEventResponse response = referAndRewardInternalApiService.checkRewardEligibility(rewardEventRequest);

        assertFalse(response.isRewardEligible());
        verify(referAndRewardRepository, times(1)).getTotalNumberOfTransactionByEventTypeAndTransactionTypeAndMobileNumber(
            "BILL_PAYMENT", StringConstants.BBPS_TRANSACTION_TYPE, "9876543210");
    }

    @Test
    void checkRewardEligibilityBankEligibleFirstTransactionAmountMeetsCriteria() {
        RewardEventRequest rewardEventRequest = mockRefeAndRewardEventRequest.getBankEventRequest();
        rewardEventRequest.setTransactionAmount(1000.0);
        when(propertiesConfig.getImpsCriteria()).thenReturn("500.0");
        when(referAndRewardRepository.countTransactionsWithAmountGreaterThanOrEqual(
            "BANK_TRANSFER", "IMPS_Transfer", "9876543210", BigDecimal.valueOf(1000.0))).thenReturn(0);

        RewardEventResponse response = referAndRewardInternalApiService.checkRewardEligibility(rewardEventRequest);

        assertTrue(response.isRewardEligible());
        verify(referAndRewardRepository, times(1)).countTransactionsWithAmountGreaterThanOrEqual(
            "BANK_TRANSFER", "IMPS_Transfer", "9876543210", BigDecimal.valueOf(1000.0));
    }

    @Test
    void checkRewardEligibilityBankIneligibleFirstTransactionAmountBelowCriteria() {
        RewardEventRequest rewardEventRequest = mockRefeAndRewardEventRequest.getBankEventRequest();
        rewardEventRequest.setTransactionSubType("NEFT");
        rewardEventRequest.setTransactionAmount(200.0);

        when(propertiesConfig.getNeftCriteria()).thenReturn("500.0");
        when(referAndRewardRepository.countTransactionsWithAmountGreaterThanOrEqual(
            "BANK_TRANSFER", "NEFT_Transfer", "9876543210", BigDecimal.valueOf(200.0))).thenReturn(0);

        RewardEventResponse response = referAndRewardInternalApiService.checkRewardEligibility(rewardEventRequest);

        assertFalse(response.isRewardEligible());
        verify(referAndRewardRepository, times(1)).countTransactionsWithAmountGreaterThanOrEqual(
            "BANK_TRANSFER", "NEFT_Transfer", "9876543210", BigDecimal.valueOf(200.0));
    }

    @Test
    void checkRewardEligibilityBankIneligibleNotFirstTransactionAmountMeetsCriteria() {
        RewardEventRequest rewardEventRequest = mockRefeAndRewardEventRequest.getBankEventRequest();
        rewardEventRequest.setTransactionSubType("RTGS");
        rewardEventRequest.setTransactionAmount(1500.0);

        when(propertiesConfig.getRtgsCriteria()).thenReturn("1000.0");
        when(referAndRewardRepository.countTransactionsWithAmountGreaterThanOrEqual(
            "BANK_TRANSFER", "RTGS_Transfer", "9876543210", BigDecimal.valueOf(1500.0))).thenReturn(1);

        RewardEventResponse response = referAndRewardInternalApiService.checkRewardEligibility(rewardEventRequest);

        assertFalse(response.isRewardEligible());
        verify(referAndRewardRepository, times(1)).countTransactionsWithAmountGreaterThanOrEqual(
            "BANK_TRANSFER", "RTGS_Transfer", "9876543210", BigDecimal.valueOf(1500.0));
    }

    @Test
    void checkRewardEligibilityBankEligiblePayeeAdditionFirstTransaction() {
        RewardEventRequest rewardEventRequest = mockRefeAndRewardEventRequest.getBankEventRequest();
        rewardEventRequest.setEventType(StringConstants.PAYEE_EDITION_EVENT_TYPE);
        rewardEventRequest.setTransactionSubType("Payee_addition");
        rewardEventRequest.setTransactionAmount(null);

        when(referAndRewardRepository.countTransactionsWithAmountGreaterThanOrEqual(
            StringConstants.PAYEE_EDITION_EVENT_TYPE, null, "9876543210", BigDecimal.valueOf(0.0))).thenReturn(0);

        RewardEventResponse response = referAndRewardInternalApiService.checkRewardEligibility(rewardEventRequest);

        assertTrue(response.isRewardEligible());
        verify(referAndRewardRepository, times(1)).countTransactionsWithAmountGreaterThanOrEqual(
            StringConstants.PAYEE_EDITION_EVENT_TYPE, null, "9876543210", BigDecimal.valueOf(0.0));
    }

    @Test
    void checkRewardEligibilityBankIneligiblePayeeAdditionNotFirstTransaction() {
        RewardEventRequest rewardEventRequest = mockRefeAndRewardEventRequest.getBankEventRequest();
        rewardEventRequest.setEventType(StringConstants.PAYEE_EDITION_EVENT_TYPE);
        rewardEventRequest.setTransactionSubType("Payee_addition");
        rewardEventRequest.setTransactionAmount(null); // Amount is not relevant for payee addition

        when(referAndRewardRepository.countTransactionsWithAmountGreaterThanOrEqual(
            StringConstants.PAYEE_EDITION_EVENT_TYPE, null, "9876543210", BigDecimal.valueOf(0.0))).thenReturn(1);

        RewardEventResponse response = referAndRewardInternalApiService.checkRewardEligibility(rewardEventRequest);

        assertFalse(response.isRewardEligible());
        verify(referAndRewardRepository, times(1)).countTransactionsWithAmountGreaterThanOrEqual(
            StringConstants.PAYEE_EDITION_EVENT_TYPE, null, "9876543210", BigDecimal.valueOf(0.0));
    }

    @Test
    void checkRewardEligibilityUnknownModuleType() {
        RewardEventRequest rewardEventRequest = new RewardEventRequest();
        rewardEventRequest.setModuleType("UNKNOWN");

        RewardEventResponse response = referAndRewardInternalApiService.checkRewardEligibility(rewardEventRequest);

        assertFalse(response.isRewardEligible());
        verifyNoInteractions(propertiesConfig, referAndRewardRepository, loggerUtils);
    }
}