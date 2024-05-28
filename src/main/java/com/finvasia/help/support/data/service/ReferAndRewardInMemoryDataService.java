package com.finvasia.help.support.data.service;

import com.amazonaws.services.s3.AmazonS3;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.help.support.data.config.PropertiesConfig;
import com.finvasia.help.support.data.util.Converter;
import com.finvasia.help.support.data.util.Validator;
import org.springframework.stereotype.Service;

@Service
public class ReferAndRewardInMemoryDataService {

    private LoggerUtils loggerUtils;
    private PropertiesConfig propertiesConfig;
    private AmazonS3 amazonS3;
    private Converter converter;
    private Validator validator;

    public ReferAndRewardInMemoryDataService(LoggerUtils loggerUtils,
        PropertiesConfig propertiesConfig, AmazonS3 amazonS3, Converter converter,
        Validator validator) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.amazonS3 = amazonS3;
        this.converter = converter;
        this.validator = validator;
    }

    public void readDataFromS3() {
        loggerUtils.printLogStatement(LogLevelEnum.INFO,
            "Start reading category/subcategories/questions from S3");

    }

}