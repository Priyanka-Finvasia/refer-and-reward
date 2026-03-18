package com.finvasia.refer.reward.data.config;

import com.finvasia.common.utils.AmazonS3Utils;
import com.finvasia.refer.reward.data.dto.RewardMessageConfig;
import com.finvasia.refer.reward.data.dto.UpiRewardCampaignConfig;
import com.finvasia.refer.reward.data.util.Converter;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.zaxxer.hikari.HikariDataSource;

import java.util.Map;
import javax.sql.DataSource;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;


@Configuration
@RequiredArgsConstructor
public class BeanConfig {

    private final PropertiesConfig propertiesConfig;
    private final AmazonS3Utils amazonS3Utils;
    private final Gson gson;
    private final Converter converter;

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
    @RefreshScope
    public Map<String, Object> referAndRewardData() {

        return convertStringToMap(propertiesConfig.getReferAndRewardFileUrl(), propertiesConfig.getS3BucketName());

    }

 /*   @Bean(name = "referAndRewardMessage")
    @RefreshScope
    public RewardMessageConfig referAndRewardMessage() {
        return convertStringToMap(propertiesConfig.getRewardMessageFileUrl(), propertiesConfig.getS3BucketName());
    }*/

    @Bean(name = "referAndRewardMessage")
    public RewardMessageConfig referAndRewardMessage() {

        String rewardString = amazonS3Utils.readFileAsStringFromS3(propertiesConfig.getS3BucketName(), propertiesConfig.getRewardMessageFileUrl());

        if (rewardString == null || rewardString.isEmpty()) {
            throw new RuntimeException("UPI Reward campaign config not found in S3");
        }

        return converter.convertJsonToObject(rewardString, RewardMessageConfig.class);
    }


    @Bean(name = "eligibilityMessage")
    @RefreshScope
    public Map<String, Object> eligibilityMessage() {
        return convertStringToMap(propertiesConfig.getEligibilityRewardMessageFileUrl(), propertiesConfig.getS3BucketName());
    }

    private Map<String, Object> convertStringToMap(String eligibilityRewardMessageFileUrl, String s3BucketName) {
        String rewardString = amazonS3Utils.readFileAsStringFromS3(s3BucketName, eligibilityRewardMessageFileUrl);

        return gson.fromJson(rewardString, new TypeToken<Map<String, Object>>() {
        }.getType());
    }

    @Bean(name = "taskExecutor")
    TaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor taskExecutor = new ThreadPoolTaskExecutor();
        taskExecutor.setMaxPoolSize(propertiesConfig.getPoolSize());
        taskExecutor.setQueueCapacity(propertiesConfig.getQueueCapacity());
        taskExecutor.afterPropertiesSet();
        return taskExecutor;
    }

    @Bean(name = "rewardMessageMap")
    public Map<String, String> rewardMessageMap() {
        String rewardString = amazonS3Utils.readFileAsStringFromS3(propertiesConfig.getS3BucketName(), propertiesConfig.getTransactionHisotryMessageFileUrl());

        return gson.fromJson(rewardString, new TypeToken<Map<String, String>>() {
        }.getType());
    }

    @Bean(name = "upiRewardCampaignConfig")
    public UpiRewardCampaignConfig upiRewardCampaignConfig() {

        String rewardString = amazonS3Utils.readFileAsStringFromS3(propertiesConfig.getS3BucketName(), propertiesConfig.getUpiRewardCampaignConfigUrl());

        if (rewardString == null || rewardString.isEmpty()) {
            throw new RuntimeException("UPI Reward campaign config not found in S3");
        }
        UpiRewardCampaignConfig upiRewardCampaignConfig = gson.fromJson(rewardString, UpiRewardCampaignConfig.class);

        return upiRewardCampaignConfig;
    }

}