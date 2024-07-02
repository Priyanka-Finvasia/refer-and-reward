package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.AccessTokenResponse;
import com.finvasia.refer.reward.data.dto.SsoTokenResponse;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.model.SsoAuthTokenResponse;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import com.google.gson.Gson;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {

    private LoggerUtils loggerUtils;
    private PropertiesConfig propertiesConfig;
    private Converter converter;
    private Gson gson;
    private RestUtils restUtils;
    private EncryptDecryptUtil encryptDecryptUtil;
    private HmacSignatureService hmacSignatureService;
    private UserProfile userProfile;

    public AuthenticationService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
        Converter converter, Gson gson, RestUtils restUtils,
        EncryptDecryptUtil encryptDecryptUtil,
        HmacSignatureService hmacSignatureService, UserProfile userProfile) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.converter = converter;
        this.gson = gson;
        this.restUtils = restUtils;
        this.encryptDecryptUtil = encryptDecryptUtil;
        this.hmacSignatureService = hmacSignatureService;
        this.userProfile = userProfile;
    }

    public AccessTokenResponse getAuthToken(HttpServletRequest httpServletRequest) {

        // Generate a unique nonce and get the current Unix timestamp
        String nonce = UUID.randomUUID().toString();
        long unixTimestamp = Instant.now().getEpochSecond();

        // Retrieve required properties from the configuration
        String requestUri = propertiesConfig.getSsoAccessTokenApiUrl();
        String ssoTokenClientSecret = propertiesConfig.getSsoTokenClientSecret();
        String ssoTokenClientKey = propertiesConfig.getSsoTokenClientKey();
        String ssoTokenClientId = propertiesConfig.getSsoTokenClientId();

        // Generate HMAC signature for the request
        String signAuth = hmacSignatureService.generateHmacSignature(
            ssoTokenClientId, ssoTokenClientSecret, ssoTokenClientKey,
            StringConstants.HTTP_METHOD, nonce, unixTimestamp, requestUri, StringConstants.PAYLOAD
        );

        // Call the integration API to get the SSO authentication response
        SsoTokenResponse ssoAuthTokenResponse = (SsoTokenResponse) callIntegrationApi(
            nonce, unixTimestamp, requestUri, StringConstants.PAYLOAD, signAuth,
            SsoTokenResponse.class, null, null
        );

        if (ssoAuthTokenResponse != null) {
            // Log the access token received from the SSO authentication response
            loggerUtils.printLogStatement(LogLevelEnum.INFO,
                ssoAuthTokenResponse.getData().getAccessToken());

            // Construct the SSO token URL using the mobile number from the user profile
            String ssoTokenUrl =
                propertiesConfig.getSsoAuthTokenApiUrl() + userProfile.getMobileNumber();

            // Generate HMAC signature for the SSO token request
            String ssoSignAuth = hmacSignatureService.generateHmacSignature(
                ssoTokenClientId, ssoTokenClientSecret, ssoTokenClientKey,
                StringConstants.HTTP_METHOD, nonce, unixTimestamp, ssoTokenUrl,
                StringConstants.PAYLOAD
            );

            // Retrieve the client's IP address from the HTTP servlet request
            String ipAddress = getRemoteAddr(httpServletRequest);

            // Call the integration API to get the SSO token response
            SsoTokenResponse ssoAccessTokenFinalResponse = (SsoTokenResponse) callIntegrationApi(
                nonce, unixTimestamp, ssoTokenUrl, StringConstants.PAYLOAD, ssoSignAuth,
                SsoTokenResponse.class,
                ssoAuthTokenResponse.getData().getAccessToken(), ipAddress
            );

            if (ssoAccessTokenFinalResponse != null && !ssoAccessTokenFinalResponse.isSuccess()) {
                throw new ValidationException(ssoAccessTokenFinalResponse.getMessage());
            }

            if (ssoAccessTokenFinalResponse != null && ssoAccessTokenFinalResponse.isSuccess()
                && ssoAccessTokenFinalResponse.getData() != null) {
                // Log the SSO token received from the SSO token response
                loggerUtils.printLogStatement(LogLevelEnum.INFO,
                    ssoAccessTokenFinalResponse.getData().getSsoToken());
                SsoAuthTokenResponse ssoAccessToken = ssoAccessTokenFinalResponse.getData();
                return AccessTokenResponse.builder().ssoToken(ssoAccessToken.getSsoToken())
                    .expiresIn(ssoAccessToken.getExpiresIn()).ssoUrl(ssoAccessToken.getSsoUrl())
                    .build();
            }
        }

        throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
    }

    public Object callIntegrationApi(String nonce, long unixTimestamp, String apiUrl,
        String requestBody, String signAuth, Class<?> responseClass,
        String ssoSignAuthToken, String ipAddress) {
        // Prepare HTTP entity with appropriate headers and body
        HttpEntity<String> httpEntity = prepareHttpEntityForAPI(requestBody, signAuth,
            ssoSignAuthToken, ipAddress);

        // Log API call initiation
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Calling integration API at: {}", apiUrl);

        // Make the API call and retrieve the response
        ResponseEntity<String> responseEntity = restUtils.callRestApiGetResponseEntity(
            HttpMethod.POST, apiUrl, httpEntity.getHeaders(), httpEntity.getBody(),
            ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR
        );

        // Log complete response from the integration API
        loggerUtils.printLogStatement(LogLevelEnum.INFO,
            "Complete response from integration API: {}", responseEntity);

        // Handle successful response (2xx status codes)
        if (responseEntity.getStatusCode().is2xxSuccessful()) {
            String responseBody = responseEntity.getBody();

            // Validate presence of response body
            if (responseBody == null) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "Empty response from vendor");
                throw new ValidationException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
            }

            // Decrypt the response from the vendor
            String decryptedResponse = encryptDecryptUtil.decryptionSsoResponse(
                responseBody, propertiesConfig.getSsoResponseEncryptionKey().getBytes()
            );

            // Verify signature
            String createdSignAuth = hmacSignatureService.generateHmacSignature(
                propertiesConfig.getSsoTokenClientId(), propertiesConfig.getSsoTokenClientSecret(),
                propertiesConfig.getSsoTokenClientKey(), StringConstants.HTTP_SUCCESS, nonce,
                unixTimestamp, apiUrl,
                decryptedResponse
            );

            // Verify received signature
            List<String> receivedSignAuthHeader = responseEntity.getHeaders()
                .get(StringConstants.SIGN_AUTH);
            if (receivedSignAuthHeader != null && !receivedSignAuthHeader.isEmpty()) {
                String receivedSignAuth = receivedSignAuthHeader.get(0);

                if (createdSignAuth.equals(receivedSignAuth)) {
                    loggerUtils.printLogStatement(LogLevelEnum.INFO,
                        "Signature verified successfully");
                } else {
                    throw new ValidationException(
                        ReferAndRewardDataServiceErrorMessageCodeEnum.REFER_API_INVALID_RESPONSE);
                }
            }

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Decrypted Response Body: {}",
                decryptedResponse);

            // Convert JSON response to specified response class
            return converter.convertJsonToObject(decryptedResponse, responseClass);
        } else {
            // Handle unsuccessful API call
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                "Error calling integration API at: {}. Status code: {}", apiUrl,
                responseEntity.getStatusCode());
            throw new ValidationException(
                ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
        }
    }

    private HttpEntity<String> prepareHttpEntityForAPI(String requestBody, String signAuth,
        String ssoSignAuthToken, String ipAddress) {
        // Set up headers
        HttpHeaders headers = new HttpHeaders();
        headers.set("client_id", propertiesConfig.getSsoTokenClientId());
        headers.set("sign_auth", signAuth);

        // Add Authorization and user_ip headers if ssoSignAuthToken is provided
        if (ssoSignAuthToken != null) {
            headers.add("Authorization", "Bearer " + ssoSignAuthToken);
            headers.add("user_ip", ipAddress);
        }

        // Set content type to application/json
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Create request entity with headers and payload
        HttpEntity<String> httpEntity = new HttpEntity<>(requestBody, headers);

        // Log the HTTP entity creation
        loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "Prepared HttpEntity for API call: {}",
            httpEntity);

        return httpEntity;
    }


    private String getRemoteAddr(HttpServletRequest request) {
        String ipFromHeader = request.getHeader("X-FORWARDED-FOR");
        if (ipFromHeader != null && ipFromHeader.length() > 0) {
            return ipFromHeader;
        }
        return request.getRemoteAddr();
    }

}
