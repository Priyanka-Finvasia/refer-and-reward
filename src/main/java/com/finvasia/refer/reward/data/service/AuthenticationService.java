package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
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

    public AuthenticationService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
        Converter converter, Gson gson, RestUtils restUtils,
        EncryptDecryptUtil encryptDecryptUtil, UserProfile userProfile,
        HmacSignatureService hmacSignatureService) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.converter = converter;
        this.gson = gson;
        this.restUtils = restUtils;
        this.encryptDecryptUtil = encryptDecryptUtil;
        this.userProfile = userProfile;
        this.hmacSignatureService = hmacSignatureService;
    }

    public Object getAuthToken(HttpServletRequest httpServletRequest) {
        String mobileNumber = userProfile.getMobileNumber();

        /*SsoAuthenticationResponse ssoAuthenticationResponse = (SsoAuthenticationResponse) callIntegrationApi(
            propertiesConfig.getReferAndRewardProcessEventApiUrl(), eventRequest,
            SsoAuthenticationResponse.class, true, true);*/

        String nonce = ragetRandomNumberGenerate();
        return null;
    }

    /**
     * Calls the integration API with the specified URL, request body, and handles authentication
     * headers.
     *
     * @param apiUrl              The URL of the integration API.
     * @param requestBody         The request body to send.
     * @param responseClass       The expected response class type.
     * @param authTokenHeaderSkip Flag indicating whether to skip authentication header.
     * @param encryptedBody       Flag indicating whether the request body is encrypted.
     * @return The deserialized response object.
     * @throws ValidationException If there is an error or no data found in the response.
     */
    public Object callIntegrationApi(String apiUrl, Object requestBody, Class<?> responseClass,
        boolean authTokenHeaderSkip, boolean encryptedBody) {
        // Prepare HTTP entity with appropriate headers and body
        HttpEntity<String> httpEntity = prepareHttpEntityForAPI();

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

            // Decrypt and verify response if authentication header was skipped
            if (authTokenHeaderSkip) {
                String decryptedResponse = decryptAndVerifyResponse(responseBody);
                if (decryptedResponse == null) {
                    throw new ValidationException(
                        ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
                }
                return converter.convertJsonToObject(decryptedResponse, responseClass);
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

    private HttpEntity<String> prepareHttpEntityForAPI() {
        // Convert the request body object to a plain string

        // Create HttpHeaders for the API request
        HttpHeaders apiHeaders = new HttpHeaders();
        apiHeaders.set("client_id", userProfile.getMobileNumber());
        apiHeaders.set("sign_auth", );

        return new HttpEntity<>(null, apiHeaders);
    }

}
