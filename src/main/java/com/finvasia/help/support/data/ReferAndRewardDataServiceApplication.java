package com.finvasia.help.support.data;

import com.finvasia.help.support.data.service.ReferAndRewardInMemoryDataService;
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

    private ReferAndRewardInMemoryDataService referAndRewardInMemoryDataService;

    public ReferAndRewardDataServiceApplication(
        ReferAndRewardInMemoryDataService referAndRewardInMemoryDataService) {
        super();
        this.referAndRewardInMemoryDataService = referAndRewardInMemoryDataService;
    }

    public static void main(String[] args) {
        SpringApplication.run(ReferAndRewardDataServiceApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        referAndRewardInMemoryDataService.readDataFromS3();
    }

}
