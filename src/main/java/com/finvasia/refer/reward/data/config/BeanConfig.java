package com.finvasia.refer.reward.data.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import javax.sql.DataSource;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class BeanConfig {

    private PropertiesConfig propertiesConfig;

    public BeanConfig(PropertiesConfig propertiesConfig) {
        super();
        this.propertiesConfig = propertiesConfig;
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
    Gson getGson() {
        return new GsonBuilder().serializeNulls().create();
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

}