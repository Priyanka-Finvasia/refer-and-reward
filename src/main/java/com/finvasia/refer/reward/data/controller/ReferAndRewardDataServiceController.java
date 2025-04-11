package com.finvasia.refer.reward.data.controller;

import static com.finvasia.refer.reward.data.constants.Constants.RegexpPattern.ID_PATTERN;
import static com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants.RESPONSE_FAILURE;
import static com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants.RESPONSE_SUCCESS;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.refer.reward.data.constants.Constants.ReferAndRewardDataServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants;
import com.finvasia.refer.reward.data.dto.CustomerEventRequest;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.dto.CustomerTransactionRequest;
import com.finvasia.refer.reward.data.dto.StringMessageResponse;
import com.finvasia.refer.reward.data.service.AsyncService;
import com.finvasia.refer.reward.data.service.ReferAndRewardDataService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ReferAndRewardDataServiceApi.API_PREFIX)
@Validated
public class ReferAndRewardDataServiceController extends GenericController {

    private final AsyncService asyncService;

    private final ReferAndRewardDataService referAndRewardDataService;

    public ReferAndRewardDataServiceController(
            AsyncService asyncService, ReferAndRewardDataService referAndRewardDataService) {
        this.asyncService = asyncService;
        this.referAndRewardDataService = referAndRewardDataService;
    }

    @PostMapping(ReferAndRewardDataServiceApi.API_PROCESS_CUSTOMER)
    public ResponseEntity<ResponseBO<Object>> processCustomer(
            @Valid @NotNull @RequestBody CustomerReferAndRewardRequest customerReferAndRewardRequest,
            HttpServletRequest httpServletRequest) {
        asyncService.processCustomerAsync(
                customerReferAndRewardRequest);
        return sendResponse(StringMessageResponse.builder()
                        .message(ResponseMessageConstants.PROCESS_START_SUCCESS)
                        .build()
                , ResponseMessageConstants.RESPONSE_SUCCESS,
                httpServletRequest);
    }

    @PostMapping(ReferAndRewardDataServiceApi.API_PROCESS_TRANSACTION)
    public ResponseEntity<ResponseBO<Object>> processTransaction(
            @Valid @NotNull @RequestBody CustomerTransactionRequest customerTransactionRequest,
            HttpServletRequest httpServletRequest) {
        asyncService.processTransactionAsync(
                customerTransactionRequest);
        return sendResponse(StringMessageResponse.builder()
                        .message(ResponseMessageConstants.PROCESS_START_SUCCESS)
                        .build(), ResponseMessageConstants.RESPONSE_SUCCESS,
                httpServletRequest);
    }

    @PostMapping(ReferAndRewardDataServiceApi.API_PROCESS_EVENT)
    public ResponseEntity<ResponseBO<Object>> processEvent(
            @Valid @NotNull @RequestBody CustomerEventRequest customerEventRequest,
            HttpServletRequest httpServletRequest) {
        asyncService.processEventAsync(
                customerEventRequest);
        return sendResponse(StringMessageResponse.builder()
                        .message(ResponseMessageConstants.PROCESS_START_SUCCESS)
                        .build(), ResponseMessageConstants.RESPONSE_SUCCESS,
                httpServletRequest);
    }

    @GetMapping(ReferAndRewardDataServiceApi.UNLOCK_REWARDS)
    public ResponseEntity<ResponseBO<StringMessageResponse>> unlockRewards(@RequestParam("refer-rewards-id")
    @Pattern(regexp = ID_PATTERN, message = "refer-rewards-id must be numeric") @NotBlank(message = "refer-rewards-id cannot be empty")
    String referRewardsId, HttpServletRequest httpServletRequest){

        String result =  referAndRewardDataService.unlockRewards(
            referRewardsId) >0 ? RESPONSE_SUCCESS : RESPONSE_FAILURE;

        return sendResponse(StringMessageResponse.builder()
                .message(result)
                .build(), ResponseMessageConstants.RESPONSE_SUCCESS,
            httpServletRequest);
    }

}