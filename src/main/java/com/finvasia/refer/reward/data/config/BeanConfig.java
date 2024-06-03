package com.finvasia.refer.reward.data.config;

import com.amazonaws.services.dynamodbv2.AmazonDynamoDB;
import com.finvasia.common.utils.RestUtils;
import com.google.gson.Gson;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BeanConfig {

    private final PropertiesConfig propertiesConfig;
    private final AmazonDynamoDB amazonDynamoDB;
    private final RestUtils restUtils;
    private final Gson defaultGson;

    public BeanConfig(PropertiesConfig propertiesConfig, AmazonDynamoDB amazonDynamoDB,
        RestUtils restUtils, Gson defaultGson) {
        super();
        this.propertiesConfig = propertiesConfig;
        this.amazonDynamoDB = amazonDynamoDB;
        this.restUtils = restUtils;
        this.defaultGson = defaultGson;
    }

}