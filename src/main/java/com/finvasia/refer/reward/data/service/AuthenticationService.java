package com.finvasia.refer.reward.data.service;

import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.google.gson.Gson;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final Converter converter;
    private final Gson gson;
    private final RestUtils restUtils;
    private final EncryptDecryptUtil encryptDecryptUtil;

    public AuthenticationService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
        Converter converter, Gson gson, RestUtils restUtils,
        EncryptDecryptUtil encryptDecryptUtil) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.converter = converter;
        this.gson = gson;
        this.restUtils = restUtils;
        this.encryptDecryptUtil = encryptDecryptUtil;
    }

    public Object getAuthToken(HttpServletRequest httpServletRequest) {

        return null;
    }
}
