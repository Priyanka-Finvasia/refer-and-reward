package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.dto.SsoAuthenticationResponse;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import com.google.gson.Gson;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final Converter converter;
    private final Gson gson;
    private final RestUtils restUtils;
    private final EncryptDecryptUtil encryptDecryptUtil;
    private UserProfile userProfile;
    private final HmacSignatureService hmacSignatureService;
    private final RandomNumberUtility randomNumberUtility;

    public AuthenticationService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
        Converter converter, Gson gson, RestUtils restUtils,
        EncryptDecryptUtil encryptDecryptUtil, UserProfile userProfile,
        HmacSignatureService hmacSignatureService, RandomNumberUtility randomNumberUtility) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.converter = converter;
        this.gson = gson;
        this.restUtils = restUtils;
        this.encryptDecryptUtil = encryptDecryptUtil;
        this.userProfile = userProfile;
        this.hmacSignatureService = hmacSignatureService;
        this.randomNumberUtility = randomNumberUtility;
    }

    public Object getAuthToken(HttpServletRequest httpServletRequest) {
        String mobileNumber = "9478833696";/*userProfile.getMobileNumber()*/

        String nonce = randomNumberUtility.getRandomNumberGenerate();
        String requestUri = propertiesConfig.getSsoTokenApiUrl();
        String signAuth = hmacSignatureService.createHmacRequestSignatureGeneration("",
            requestUri, mobileNumber,
            HttpMethod.POST.name(), nonce);

        SsoAuthenticationResponse ssoAuthenticationResponse = (SsoAuthenticationResponse) callIntegrationApi(
            requestUri, null, signAuth, SsoAuthenticationResponse.class);

        if(ssoAuthenticationResponse != null){

        }

        return ssoAuthenticationResponse;
    }

    public Object callIntegrationApi(String apiUrl, Object requestBody,
        String signAuth, Class<?> responseClass) {
        // Prepare HTTP entity with appropriate headers and body
        HttpEntity<Object> httpEntity = prepareHttpEntityForAPI(requestBody, signAuth);

        // Log API call initiation
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Calling integration API at: {}", apiUrl);

        // Make the API call and retrieve the response
        ResponseEntity<String> responseEntity = restUtils.callRestApiGetResponseEntity(
            HttpMethod.POST, apiUrl, httpEntity.getHeaders(), httpEntity.getBody(),
            ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR);

        // Log complete response from the integration API
        loggerUtils.printLogStatement(LogLevelEnum.INFO,
            "Complete response from integration API: {}", responseEntity);

        // Handle successful response (2xx status codes)
        if (responseEntity.getStatusCode().is2xxSuccessful()) {
            String responseBody = responseEntity.getBody();

            // Validate presence of response body
            if (responseBody == null) {
                throw new ValidationException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
            }

            // Convert JSON response to specified response class
            return converter.convertJsonToObject(responseBody, responseClass);
        } else {
            // Handle unsuccessful API call
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                "ERROR: calling integration API at: {}. Error details: {}", apiUrl);
            throw new ValidationException(
                ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
        }
    }

    private HttpEntity<Object> prepareHttpEntityForAPI(Object requestBody, String signAuth) {

        // Create HttpHeaders for the API request
        HttpHeaders apiHeaders = new HttpHeaders();
        apiHeaders.set("client_id", propertiesConfig.getClientId());
        apiHeaders.set("sign_auth", signAuth);
        apiHeaders.setContentLength(0);
        return new HttpEntity<>(apiHeaders);
    }

}
