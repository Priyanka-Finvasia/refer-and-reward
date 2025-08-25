package com.finvasia.refer.reward.data.controller;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.utils.ErrorCodeUtils;
import com.finvasia.refer.reward.data.config.StaticConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(Constants.ReferAndRewardDataServiceApi.API_PREFIX)
public class DownTimeConfigController extends GenericController {

    private final StaticConfig staticConfig;

    public DownTimeConfigController(StaticConfig staticConfig, ErrorCodeUtils errorCodeUtils) {
        super(errorCodeUtils);
        this.staticConfig = staticConfig;
    }

    @GetMapping(Constants.ReferAndRewardDataServiceApi.SET_DOWN_TIME_FLAG)
    public ResponseEntity<String> setDownTimeFlag(
        @RequestParam(value = "down_time_flag", required = true) boolean downTimeFlag) {

        staticConfig.setDownTimeEnableForReferAndReward(downTimeFlag);

        return new ResponseEntity<>("Refer and Reward down time flag changed to : " + downTimeFlag,
            HttpStatus.OK);
    }

    @GetMapping(Constants.ReferAndRewardDataServiceApi.GET_DOWN_TIME_FLAG)
    public ResponseEntity<String> setDownTimeFlag() {
        return new ResponseEntity<>("Refer and Reward Down Time flag : "
            + staticConfig.isDownTimeEnableForReferAndRewardFlag(),
            HttpStatus.OK);
    }

}
