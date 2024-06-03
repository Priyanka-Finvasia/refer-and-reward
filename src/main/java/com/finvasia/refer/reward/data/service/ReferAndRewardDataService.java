package com.finvasia.refer.reward.data.service;

import com.amazonaws.services.s3.AmazonS3;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.util.Converter;
import org.springframework.stereotype.Service;

@Service
public class ReferAndRewardDataService {

    private LoggerUtils loggerUtils;
    private PropertiesConfig propertiesConfig;
    private AmazonS3 amazonS3;
    private Converter converter;

    public ReferAndRewardDataService(LoggerUtils loggerUtils,
        PropertiesConfig propertiesConfig, AmazonS3 amazonS3, Converter converter) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.amazonS3 = amazonS3;
        this.converter = converter;
    }

    public void readDataFromS3() {
        loggerUtils.printLogStatement(LogLevelEnum.INFO,
            "Start reading from S3");

    }

}