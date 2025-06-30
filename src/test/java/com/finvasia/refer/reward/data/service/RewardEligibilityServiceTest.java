package com.finvasia.refer.reward.data.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.NbFileUtilityUtils;
import com.finvasia.nbauth.service.AuthS3Service;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.nbdb.repository.UserRepository;
import com.finvasia.nbdb.repository.UserUpiTransactionsRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.RewardEventResponse;
import com.finvasia.refer.reward.data.mockObjects.MockReferAndRewardEventRequest;
import com.finvasia.refer.reward.data.util.Converter;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import javax.xml.bind.ValidationException;

class RewardEligibilityServiceTest {

    @Mock
    private ReferAndRewardRepository referAndRewardRepository;
    @Mock
    private RewardTransactionDetailRepository rewardTransactionDetailRepository;
    @Mock
    private NbFileUtilityUtils nbFileUtilityUtils;
    @Mock
    private Gson gson;
    @Mock
    private PropertiesConfig propertiesConfig;
    @Mock
    private LoggerUtils loggerUtils;
    @InjectMocks
    private RewardEligibilityService rewardEligibilityService;

    private Converter convertUtils;

    private Map<String, Object> referAndRewardFileMap;

    private MockReferAndRewardEventRequest mockReferAndRewardEventRequest;

    private ObjectMapper objectMapper;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserUpiTransactionsRepository userUpiTransactionsRepository;

    @Mock
    private  AuthS3Service authS3Service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        objectMapper = new ObjectMapper();
        convertUtils = new Converter(objectMapper, loggerUtils, gson);
        referAndRewardFileMap = new HashMap<>();
        rewardEligibilityService = new RewardEligibilityService(referAndRewardRepository, loggerUtils, referAndRewardFileMap, nbFileUtilityUtils, propertiesConfig, convertUtils,
                userRepository,userUpiTransactionsRepository,authS3Service,gson,rewardTransactionDetailRepository);
        try {
            java.lang.reflect.Field field = RewardEligibilityService.class.getDeclaredField("referAndRewardData");
            field.setAccessible(true);
            field.set(rewardEligibilityService, referAndRewardFileMap);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            e.printStackTrace();
        }

        mockReferAndRewardEventRequest = new MockReferAndRewardEventRequest();
    }

    @Test
    void testCheckRewardEligibilityBBPSEligibleByAmountForInsurance()
            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException, ValidationException {
        RewardEventRequest request = mockReferAndRewardEventRequest.getRewardEventRequest();
        request.setTransactionSubType("Insurance");
        request.setTransactionAmount(5000.00);
        referAndRewardFileMap.put(StringConstants.BBPS, mockReferAndRewardEventRequest.getMockBbpsCriteria());
        when(rewardTransactionDetailRepository.countByRewardAndTransactionSubTypeAndTransactionAmountGreaterThanEqual(any(), anyString(), any()))
                .thenReturn(0);
        Method method = RewardEligibilityService.class.getDeclaredMethod("isRewardEligibleByAmount", double.class, String.class);
        method.setAccessible(true);
        boolean result = (boolean) method.invoke(rewardEligibilityService, request.getTransactionAmount(), "5000.0");
        assertTrue((Boolean) result);
        RewardEventResponse response = rewardEligibilityService.checkRewardEligibility(request);
        assertTrue(response.isRewardEligible());
    }

    @Test
    void testCheckRewardEligibilityBBPSEligibleByAmountForInsuranceWithNotCriteriaMet()
            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException, ValidationException {
        RewardEventRequest request = mockReferAndRewardEventRequest.getRewardEventRequest();
        request.setTransactionAmount(4000.00);
        request.setTransactionSubType("Insurance");
        referAndRewardFileMap.put(StringConstants.BBPS, mockReferAndRewardEventRequest.getMockBbpsCriteria());
        when(rewardTransactionDetailRepository.countByRewardAndTransactionSubTypeAndTransactionAmountGreaterThanEqual(any(), anyString(), any())).thenReturn(0);
        Method method = RewardEligibilityService.class.getDeclaredMethod("isRewardEligibleByAmount", double.class, String.class);
        method.setAccessible(true);
        boolean result = (boolean) method.invoke(rewardEligibilityService, request.getTransactionAmount(), "5000.0");
        assertFalse((Boolean) result);
        RewardEventResponse response = rewardEligibilityService.checkRewardEligibility(request);
        assertFalse(response.isRewardEligible());
    }

    @Test
    void testCheckRewardEligibilityBBPSEligibleByAmountForInsuranceWithFirstTransaction()
            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException, ValidationException {
        RewardEventRequest request = mockReferAndRewardEventRequest.getRewardEventRequest();
        request.setTransactionAmount(6000.00);
        request.setTransactionSubType("Insurance");
        referAndRewardFileMap.put(StringConstants.BBPS, mockReferAndRewardEventRequest.getMockBbpsCriteria());
        when(rewardTransactionDetailRepository.countByRewardAndTransactionSubTypeAndTransactionAmountGreaterThanEqual(any(), anyString(), any()))
            .thenReturn(2);
        Method method = RewardEligibilityService.class.getDeclaredMethod("isRewardEligibleByAmount", double.class, String.class);
        method.setAccessible(true);
        boolean result = (boolean) method.invoke(rewardEligibilityService, request.getTransactionAmount(), "5000.0");
        RewardEventResponse response = rewardEligibilityService.checkRewardEligibility(request);
        assertTrue(response.isRewardEligible());
    }

    @Test
    void testCheckRewardEligibilityBBPSEligibleByAmountForHousing()
            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException, ValidationException {
        RewardEventRequest request = mockReferAndRewardEventRequest.getRewardEventRequest();
        request.setTransactionAmount(5000.00);
        request.setTransactionSubType("Housing");
        referAndRewardFileMap.put(StringConstants.BBPS, mockReferAndRewardEventRequest.getMockBbpsCriteria());
        when(rewardTransactionDetailRepository.countByRewardAndTransactionSubTypeAndTransactionAmountGreaterThanEqual(any(), anyString(), any()))
            .thenReturn(0);
        Method method = RewardEligibilityService.class.getDeclaredMethod("isRewardEligibleByAmount", double.class, String.class);
        method.setAccessible(true);
        boolean result = (boolean) method.invoke(rewardEligibilityService, request.getTransactionAmount(), "50000.0");
        RewardEventResponse response = rewardEligibilityService.checkRewardEligibility(request);
        assertTrue(response.isRewardEligible());
    }

    @Test
    void testNotEligibleByAmountBBPSForHousing()
            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException, ValidationException {
        RewardEventRequest request = mockReferAndRewardEventRequest.getRewardEventRequest();
        request.setTransactionAmount(2000.00);
        request.setTransactionSubType("Housing");
        referAndRewardFileMap.put(StringConstants.BBPS, mockReferAndRewardEventRequest.getMockBbpsCriteria());
        when(rewardTransactionDetailRepository.countByRewardAndTransactionSubTypeAndTransactionAmountGreaterThanEqual(any(), anyString(), any()))
            .thenReturn(0);
        Method method = RewardEligibilityService.class.getDeclaredMethod("isRewardEligibleByAmount", double.class, String.class);
        method.setAccessible(true);
        boolean result = (boolean) method.invoke(rewardEligibilityService, request.getTransactionAmount(), "5000.0");
        assertFalse((Boolean) result);
        RewardEventResponse response = rewardEligibilityService.checkRewardEligibility(request);
        assertFalse(response.isRewardEligible());
    }

    @Test
    void testCheckRewardEligibilityBBPRESSEligibleByAmountForHousingWithFirstTransaction()
            throws NoSuchMethodException, InvocationTargetException, IllegalAccessException, ValidationException {
        RewardEventRequest request = mockReferAndRewardEventRequest.getRewardEventRequest();
        request.setTransactionAmount(4000.00);
        request.setTransactionSubType("Housing");
        referAndRewardFileMap.put(StringConstants.BBPS, mockReferAndRewardEventRequest.getMockBbpsCriteria());
        when(rewardTransactionDetailRepository.countByRewardAndTransactionSubTypeAndTransactionAmountGreaterThanEqual(any(), anyString(), any()))
            .thenReturn(0);
        Method method = RewardEligibilityService.class.getDeclaredMethod("isRewardEligibleByAmount", double.class, String.class);
        method.setAccessible(true);
        boolean result = (boolean) method.invoke(rewardEligibilityService, request.getTransactionAmount(), "5000.0");
        assertFalse((Boolean) result);
        RewardEventResponse response = rewardEligibilityService.checkRewardEligibility(request);
        assertTrue(response.isRewardEligible());
    }


    @Test
    void testCheckRewardEligibilityBBPSNoCriteriaFile() throws ValidationException {
        RewardEventRequest request = mockReferAndRewardEventRequest.getRewardEventRequest();
        referAndRewardFileMap.clear();
        RewardEventResponse response = rewardEligibilityService.checkRewardEligibility(request);
        assertFalse(response.isRewardEligible());
    }


    @Test
    void testCheckRewardEligibilityBankEligible() throws ValidationException {
        RewardEventRequest rewardEventRequest = mockReferAndRewardEventRequest.getBankEventRequest();
        rewardEventRequest.setTransactionSubType("IMPS_transfer");
        rewardEventRequest.setTransactionAmount(50000.00);
        Map<String, String> bankCriteria = new HashMap<>();
        bankCriteria.put("IMPS_transfer", "50000");
        referAndRewardFileMap.put(StringConstants.BANK, bankCriteria);
        when(rewardTransactionDetailRepository.countByRewardAndTransactionSubTypeAndTransactionAmountGreaterThanEqual(any(), anyString(), any()))
            .thenReturn(0);
        Optional<ReferAndReward> referAndRewardOptional = Optional.of(mockReferAndRewardEventRequest.getReferAndReward());
        when(referAndRewardRepository.findByEventTypeAndMobileNumber(anyString(),anyString())).thenReturn(referAndRewardOptional);
        RewardEventResponse response = rewardEligibilityService.checkRewardEligibility(rewardEventRequest);
        assertTrue(response.isRewardEligible());
    }

    @Test
    void testCheckRewardEligibilityBANKNotEligible() throws ValidationException {
        RewardEventRequest rewardEventRequest = mockReferAndRewardEventRequest.getBankEventRequest();
        rewardEventRequest.setTransactionSubType("IMPS_transfer");
        rewardEventRequest.setTransactionAmount(40000.00);
        Map<String, String> bankCriteria = new HashMap<>();
        bankCriteria.put("IMPS_transfer", "50000");
        referAndRewardFileMap.put(StringConstants.BANK, bankCriteria);
        when(rewardTransactionDetailRepository.countByRewardAndTransactionSubTypeAndTransactionAmountGreaterThanEqual(any(), anyString(), any()))
            .thenReturn(0);
        Optional<ReferAndReward> referAndRewardOptional = Optional.of(mockReferAndRewardEventRequest.getReferAndReward());
        when(referAndRewardRepository.findByEventTypeAndMobileNumber(anyString(),anyString())).thenReturn(referAndRewardOptional);
        RewardEventResponse response = rewardEligibilityService.checkRewardEligibility(rewardEventRequest);
        assertFalse(response.isRewardEligible());
    }

    @Test
    void testCheckRewardEligibilityBankPayingEdition() throws ValidationException {
        RewardEventRequest request = mockReferAndRewardEventRequest.getBankEventRequest();
        request.setTransactionSubType(StringConstants.PAYEE_EDITION_EVENT_TYPE);
        request.setEventType(StringConstants.PAYEE_EDITION_EVENT_TYPE);
        Map<String, String> bankCriteria = new HashMap<>();
        bankCriteria.put("IMPS_transfer", "50000");
        referAndRewardFileMap.put(StringConstants.BANK, bankCriteria);
        when(rewardTransactionDetailRepository.countByRewardAndTransactionSubTypeAndTransactionAmountGreaterThanEqual(any(), anyString(), any()))
            .thenReturn(0);
        Optional<ReferAndReward> referAndRewardOptional = Optional.of(mockReferAndRewardEventRequest.getReferAndReward());
        when(referAndRewardRepository.findByEventTypeAndMobileNumber(anyString(),anyString())).thenReturn(referAndRewardOptional);
        RewardEventResponse response = rewardEligibilityService.checkRewardEligibility(request);
        assertTrue(response.isRewardEligible());
    }

    @Test
    void testCheckRewardEligibilityBANKNoCriteriaFile() throws ValidationException {
        RewardEventRequest request = mockReferAndRewardEventRequest.getBankEventRequest();
        request.setTransactionSubType("Payee_addition");
        referAndRewardFileMap.clear();
        Optional<ReferAndReward> referAndRewardOptional = Optional.of(mockReferAndRewardEventRequest.getReferAndReward());
        when(referAndRewardRepository.findByEventTypeAndMobileNumber(anyString(),anyString())).thenReturn(referAndRewardOptional);
        RewardEventResponse response = rewardEligibilityService.checkRewardEligibility(request);
        assertFalse(response.isRewardEligible());
    }


    @Test
    void testRefreshRewardFile() {
        when(propertiesConfig.getFileUtilityApiUrl()).thenReturn("http://example.com/file-utility");
        when(propertiesConfig.getReferAndRewardFileUrl()).thenReturn("s3://bucket/path/to/file.json");
        when(nbFileUtilityUtils.callFileUtilityAndGetFileAsBase64(anyString(), anyString())).thenReturn(java.util.Base64.getEncoder().encodeToString(mockReferAndRewardEventRequest.getMockStringContent().getBytes()));
        Type type = new TypeToken<Map<String, Object>>() {
        }.getType();
        when(gson.fromJson(anyString(), eq(type))).thenReturn(new HashMap<String, Object>() {{
            put(StringConstants.BBPS, new HashMap<String, String>() {{
                put("SUBTYPE1", "50");
                put("BillPayments",
                        List.of("1", "2").toString());
            }});
            put(StringConstants.BANK, new HashMap<String, String>() {{
                put("TRANSFER", "50");
            }});
        }});
        rewardEligibilityService.refreshRewardFile();

    }
}
