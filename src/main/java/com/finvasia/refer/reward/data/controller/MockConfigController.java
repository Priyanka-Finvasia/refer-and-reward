package com.finvasia.refer.reward.data.controller;

import com.finvasia.refer.reward.data.config.StaticConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(Constants.MockApiUrlMapping.API_PREFIX)
@Profile(value = {"qa", "dev", "local"})
@Hidden
public class MockConfigController {

    private StaticConfig staticConfig;

    public MockConfigController(StaticConfig staticConfig) {
        super();
        this.staticConfig = staticConfig;
    }

}