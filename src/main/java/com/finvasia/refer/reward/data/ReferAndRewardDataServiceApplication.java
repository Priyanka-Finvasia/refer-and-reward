package com.finvasia.refer.reward.data;

import com.finvasia.refer.reward.data.service.RewardEligibilityService;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableAsync
@ComponentScan(basePackages = {"com.finvasia"})
@EnableConfigurationProperties
@OpenAPIDefinition(servers = {
    @Server(url = "/refer-and-reward")}, info = @Info(title = "Refer And Reward Support Data Service APIs", description = "Refer And Reward Data Service APIs Information"))
@EnableScheduling
@EnableRetry
public class ReferAndRewardDataServiceApplication implements CommandLineRunner {

    @Autowired private RewardEligibilityService rewardEligibilityService;
    public static void main(String[] args) {
        SpringApplication.run(ReferAndRewardDataServiceApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        rewardEligibilityService.readReferAndRewardFileFromS3();
    }
}
