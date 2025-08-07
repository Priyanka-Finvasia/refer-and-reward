package com.finvasia.refer.reward.data.config;

import com.finvasia.common.utils.NbFileUtilityUtils;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;

import javax.sql.DataSource;
import java.util.Base64;
import java.util.Map;


@Configuration
public class BeanConfig {

    private final PropertiesConfig propertiesConfig;
    private final NbFileUtilityUtils nbFileUtilityUtils;
    private final Gson gson;

    public BeanConfig(PropertiesConfig propertiesConfig, NbFileUtilityUtils nbFileUtilityUtils,
                      Gson gson) {
        super();
        this.propertiesConfig = propertiesConfig;
        this.nbFileUtilityUtils = nbFileUtilityUtils;
        this.gson = gson;
    }

    @Bean
    DataSource getDataSource() {
        DataSourceBuilder<?> dataSourceBuilder = DataSourceBuilder.create();
        dataSourceBuilder.url(propertiesConfig.getDbUrl());
        dataSourceBuilder.username(propertiesConfig.getDbUsername());
        dataSourceBuilder.password(propertiesConfig.getDbPassword());

        HikariDataSource dataSource = dataSourceBuilder.type(HikariDataSource.class).build();
        dataSource.setPoolName("ReferAndReward-CP");

        if (propertiesConfig.getDbConnectionMaxPoolSize() != 0) {
            dataSource.setMaximumPoolSize(propertiesConfig.getDbConnectionMaxPoolSize());
        }
        if (propertiesConfig.getDbConnectionMinIdleSize() != 0) {
            dataSource.setMinimumIdle(propertiesConfig.getDbConnectionMinIdleSize());
        }
        if (propertiesConfig.getDbConnectionIdleTimeout() != 0) {
            dataSource.setIdleTimeout(propertiesConfig.getDbConnectionIdleTimeout());
        }
        if (propertiesConfig.getDbConnectionMaxLifetime() != 0) {
            dataSource.setMaxLifetime(propertiesConfig.getDbConnectionMaxLifetime());
        }
        if (propertiesConfig.getDbConnectionTimeout() != 0) {
            dataSource.setConnectionTimeout(propertiesConfig.getDbConnectionTimeout());
        }
        if (propertiesConfig.getDbConnectionLeakThreshold() != 0) {
            dataSource.setLeakDetectionThreshold(propertiesConfig.getDbConnectionLeakThreshold());
        }
        if (propertiesConfig.getDbConnectionKeepaliveTime() != 0) {
            dataSource.setKeepaliveTime(propertiesConfig.getDbConnectionKeepaliveTime());
        }

        return new TransactionAwareDataSourceProxy(dataSource);
    }

    @Bean(name = "referAndRewardData")
    public Map<String, Object> referAndRewardData() {
        String rewardString = nbFileUtilityUtils.callFileUtilityAndGetFileAsBase64(
                propertiesConfig.getFileUtilityApiUrl(),
                propertiesConfig.getReferAndRewardFileUrl()
        );
        byte[] decodedBytes = Base64.getDecoder().decode(rewardString);
        String decodedString = new String(decodedBytes);
        return gson.fromJson(decodedString, new TypeToken<Map<String, Object>>() {
        }.getType());
    }
}