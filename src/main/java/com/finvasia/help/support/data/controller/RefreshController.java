package com.finvasia.help.support.data.controller;

import com.finvasia.common.dto.ResponseBO;
import com.finvasia.help.support.data.constants.Constants;
import com.finvasia.help.support.data.constants.Constants.ResponseMessageConstants;
import com.finvasia.help.support.data.dto.StringMessageResponse;
import com.finvasia.help.support.data.service.ReferAndRewardInMemoryDataService;
import com.finvasia.common.controller.GenericController;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(Constants.RefreshApi.API_PREFIX)
@Validated
public class RefreshController extends GenericController {

	private final ReferAndRewardInMemoryDataService referAndRewardInMemoryDataService;

	public RefreshController(ReferAndRewardInMemoryDataService referAndRewardInMemoryDataService) {
		super();
		this.referAndRewardInMemoryDataService = referAndRewardInMemoryDataService;
	}

	@GetMapping(Constants.RefreshApi.REFRESH)
	public ResponseEntity<ResponseBO<Object>> refresh(HttpServletRequest httpServletRequest) {
		referAndRewardInMemoryDataService.readDataFromS3();
		StringMessageResponse stringMessageResponse = StringMessageResponse.builder().message(ResponseMessageConstants.REFRESH_SUCCESS).build();
		return sendResponse(stringMessageResponse, Constants.ResponseMessageConstants.RESPONSE_SUCCESS,
				httpServletRequest);
	}

}
