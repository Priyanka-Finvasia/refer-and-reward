package com.finvasia.help.support.data.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finvasia.help.support.data.config.PropertiesConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ContextConfiguration;

@ExtendWith(MockitoExtension.class)
@SpringBootTest
@ContextConfiguration(classes = {PropertiesConfig.class, ObjectMapper.class})
public class ReferAndRewardTestDataService {


    @BeforeEach
    void init() {

    }

}
