package com.finvasia.refer.reward.data.controller;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.common.utils.ErrorCodeUtils;
import com.finvasia.refer.reward.data.constants.Constants.ReferAndRewardDataServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants;
import com.finvasia.refer.reward.data.dto.CustomerEventRequest;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.dto.CustomerTransactionRequest;
import com.finvasia.refer.reward.data.dto.ReferAndRewardResult;
import com.finvasia.refer.reward.data.dto.StringMessageResponse;
import com.finvasia.refer.reward.data.service.RewardAsyncService;
import com.finvasia.refer.reward.data.service.ReferAndRewardDataService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.finvasia.refer.reward.data.constants.Constants.StringConstants.UPI;
import static com.finvasia.refer.reward.data.constants.Constants.StringConstants.UPI_REGISTRATION_SUCCESSFUL;

@RestController
@RequestMapping(ReferAndRewardDataServiceApi.API_PREFIX)
@Validated
public class ReferAndRewardDataServiceController extends GenericController {

    private final RewardAsyncService rewardAsyncService;
    private final ReferAndRewardDataService referAndRewardDataService;

    public ReferAndRewardDataServiceController(RewardAsyncService rewardAsyncService, ReferAndRewardDataService referAndRewardDataService, ErrorCodeUtils errorCodeUtils) {
        super(errorCodeUtils);
        this.rewardAsyncService = rewardAsyncService;
        this.referAndRewardDataService = referAndRewardDataService;
    }

    @PostMapping(ReferAndRewardDataServiceApi.API_PROCESS_CUSTOMER)
    public ResponseEntity<ResponseBO<Object>> processCustomer(
            @Valid @NotNull @RequestBody CustomerReferAndRewardRequest customerReferAndRewardRequest,
            HttpServletRequest httpServletRequest) {
        rewardAsyncService.processCustomerAsync(customerReferAndRewardRequest);
        return sendResponse(StringMessageResponse.builder().message(ResponseMessageConstants.PROCESS_START_SUCCESS).build()
                , ResponseMessageConstants.RESPONSE_SUCCESS, httpServletRequest);
    }

    @PostMapping(ReferAndRewardDataServiceApi.API_PROCESS_TRANSACTION)
    public ResponseEntity<ResponseBO<Object>> processTransaction(
            @Valid @NotNull @RequestBody CustomerTransactionRequest customerTransactionRequest,
            HttpServletRequest httpServletRequest) {
        ReferAndRewardResult referAndRewardResult = referAndRewardDataService.processTransactionRequest(customerTransactionRequest);
        if (UPI.equalsIgnoreCase(customerTransactionRequest.getEventType())) {
            return sendResponse(
                    referAndRewardResult.getEligibilityResponse().isRewardEligible(),
                    ResponseMessageConstants.RESPONSE_SUCCESS,
                    httpServletRequest);
        }
        return sendResponse(StringMessageResponse.builder().message(ResponseMessageConstants.PROCESS_START_SUCCESS).build(), ResponseMessageConstants.RESPONSE_SUCCESS,
                httpServletRequest);
    }

    @PostMapping(ReferAndRewardDataServiceApi.API_PROCESS_EVENT)
    public ResponseEntity<ResponseBO<Object>> processEvent(
            @Valid @NotNull @RequestBody CustomerEventRequest customerEventRequest,
            HttpServletRequest httpServletRequest) {
        ReferAndRewardResult referAndRewardResult = referAndRewardDataService.processEventRequest(customerEventRequest);
        if (UPI_REGISTRATION_SUCCESSFUL.equalsIgnoreCase(customerEventRequest.getEventType())) {
            return sendResponse(
                    referAndRewardResult.getEligibilityResponse().isRewardEligible(),
                    ResponseMessageConstants.RESPONSE_SUCCESS,
                    httpServletRequest);
        }
        return sendResponse(StringMessageResponse.builder().message(ResponseMessageConstants.PROCESS_START_SUCCESS).build(), ResponseMessageConstants.RESPONSE_SUCCESS, httpServletRequest);
    }
}