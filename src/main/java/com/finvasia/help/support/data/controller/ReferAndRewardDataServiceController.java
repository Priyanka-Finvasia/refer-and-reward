package com.finvasia.help.support.data.controller;

import com.finvasia.common.controller.GenericController;
import com.finvasia.help.support.data.constants.Constants.ReferAndRewardDataServiceApi;
import com.finvasia.help.support.data.service.ReferAndRewardInMemoryDataService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ReferAndRewardDataServiceApi.API_PREFIX)
@Validated
public class ReferAndRewardDataServiceController extends GenericController {

    private ReferAndRewardInMemoryDataService referAndRewardInMemoryDataService;

    public ReferAndRewardDataServiceController(
        ReferAndRewardInMemoryDataService referAndRewardInMemoryDataService) {
        super();
        this.referAndRewardInMemoryDataService = referAndRewardInMemoryDataService;
    }

}