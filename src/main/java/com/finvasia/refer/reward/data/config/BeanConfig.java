package com.finvasia.refer.reward.data.config;

import com.finvasia.common.utils.RestUtils;
import com.google.gson.Gson;
import javax.sql.DataSource;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.google.gson.GsonBuilder;

@Configuration
public class BeanConfig {

    private final PropertiesConfig propertiesConfig;
    private final RestUtils restUtils;
    private final Gson defaultGson;

    public BeanConfig(PropertiesConfig propertiesConfig,
        RestUtils restUtils, Gson defaultGson) {
        super();
        this.propertiesConfig = propertiesConfig;
        this.restUtils = restUtils;
        this.defaultGson = defaultGson;
    }

    @Bean
    DataSource getDataSource() {
        DataSourceBuilder<?> dataSourceBuilder = DataSourceBuilder.create();
        dataSourceBuilder.url(propertiesConfig.getDbUrl());
        dataSourceBuilder.username(propertiesConfig.getDbUsername());
        dataSourceBuilder.password(propertiesConfig.getDbPassword());
        return dataSourceBuilder.build();
    }

    @Bean
    Gson getGson(){
      return new GsonBuilder().serializeNulls().create();
    }

}