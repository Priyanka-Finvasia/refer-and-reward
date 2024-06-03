package com.finvasia.refer.reward.data;

import com.finvasia.refer.reward.data.service.ReferAndRewardDataService;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ComponentScan(basePackages = {"com.finvasia"})
@OpenAPIDefinition(servers = {
    @Server(url = "/refer-and-reward")}, info = @Info(title = "Refer And Reward Support Data Service APIs", description = "Refer And Reward Data Service APIs Information"))
@EnableScheduling
public class ReferAndRewardDataServiceApplication implements CommandLineRunner {

    private ReferAndRewardDataService referAndRewardDataService;

    public ReferAndRewardDataServiceApplication(
        ReferAndRewardDataService referAndRewardDataService) {
        super();
        this.referAndRewardDataService = referAndRewardDataService;
    }

    public static void main(String[] args) {
        SpringApplication.run(ReferAndRewardDataServiceApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        referAndRewardDataService.readDataFromS3();
    }

}
