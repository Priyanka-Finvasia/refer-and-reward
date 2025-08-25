package com.finvasia.refer.reward.data.controller;


import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.common.utils.ErrorCodeUtils;
import com.finvasia.refer.reward.data.constants.Constants.AuthenticationServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ReferAndRewardDataServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ResponseMessageConstants;
import com.finvasia.refer.reward.data.service.AuthenticationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ReferAndRewardDataServiceApi.API_PREFIX)
@Validated
public class AuthenticationController extends GenericController {

    private final AuthenticationService authenticationService;

    public AuthenticationController(
            AuthenticationService authenticationService, ErrorCodeUtils errorCodeUtils) {
        super(errorCodeUtils);
        this.authenticationService = authenticationService;
    }

    @GetMapping(AuthenticationServiceApi.GET_AUTH_TOKEN)
    public ResponseEntity<ResponseBO<Object>> getAuthToken(HttpServletRequest httpServletRequest) {
        Object response = authenticationService.getAuthToken(httpServletRequest);
        return sendResponse(response, ResponseMessageConstants.RESPONSE_SUCCESS,
                httpServletRequest);
    }

}
