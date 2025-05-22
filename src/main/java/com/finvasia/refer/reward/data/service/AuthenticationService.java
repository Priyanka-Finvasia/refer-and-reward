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
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AuthenticationService {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final Converter converter;
    private final RestUtils restUtils;
    private final EncryptDecryptUtil encryptDecryptUtil;
    private final HmacSignatureService hmacSignatureService;
    private final UserProfile userProfile;

    public AuthenticationService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
                                 Converter converter, RestUtils restUtils,
                                 EncryptDecryptUtil encryptDecryptUtil,
                                 HmacSignatureService hmacSignatureService, UserProfile userProfile) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.converter = converter;
        this.restUtils = restUtils;
        this.encryptDecryptUtil = encryptDecryptUtil;
        this.hmacSignatureService = hmacSignatureService;
        this.userProfile = userProfile;
    }

    public AccessTokenResponse getAuthToken(HttpServletRequest httpServletRequest) {


        String clientId = propertiesConfig.getSsoTokenClientId();

        String clientSecret = propertiesConfig.getSsoTokenClientSecret();

        String clientIKey = propertiesConfig.getSsoTokenClientKey();

        String requestUri = propertiesConfig.getSsoAccessTokenApiUrl();

        String nonce = UUID.randomUUID().toString();

        long unixTimestamp = Instant.now().getEpochSecond();

        String signAuth = hmacSignatureService.generateHmacSignature(
                StringConstants.HTTP_METHOD, nonce, unixTimestamp, requestUri, StringConstants.PAYLOAD,clientId,clientSecret,clientIKey
        );

        SsoTokenResponse ssoAuthTokenResponse = (SsoTokenResponse) callIntegrationApi(
                nonce, unixTimestamp, requestUri, StringConstants.PAYLOAD, signAuth,
                SsoTokenResponse.class, null, null
        );

        if (ssoAuthTokenResponse != null) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO,
                    ssoAuthTokenResponse.getData().getAccessToken());

            String ssoTokenUrl =
                    propertiesConfig.getSsoAuthTokenApiUrl() + userProfile.getMobileNumber();

            String ssoSignAuth = hmacSignatureService.generateHmacSignature(
                    StringConstants.HTTP_METHOD, nonce, unixTimestamp, ssoTokenUrl, StringConstants.PAYLOAD,clientId,clientSecret,clientIKey
            );

            String ipAddress = getRemoteAddr(httpServletRequest);

            SsoTokenResponse ssoAccessTokenFinalResponse = (SsoTokenResponse) callIntegrationApi(
                    nonce, unixTimestamp, ssoTokenUrl, StringConstants.PAYLOAD, ssoSignAuth,
                    SsoTokenResponse.class,
                    ssoAuthTokenResponse.getData().getAccessToken(), ipAddress
            );

            if (ssoAccessTokenFinalResponse != null && !ssoAccessTokenFinalResponse.isSuccess()) {
                throw new ValidationException(ssoAccessTokenFinalResponse.getMessage());
            }

            if (ssoAccessTokenFinalResponse != null && ssoAccessTokenFinalResponse.getData() != null) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO,
                        ssoAccessTokenFinalResponse.getData().getSsoToken());
                SsoAuthTokenResponse ssoAccessToken = ssoAccessTokenFinalResponse.getData();
                return AccessTokenResponse.builder().ssoToken(ssoAccessToken.getSsoToken())
                        .expiresIn(ssoAccessToken.getExpiresIn()).ssoUrl(ssoAccessToken.getSsoUrl())
                        .build();
            }
        }

        throw new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
    }

    public Object callIntegrationApi(String nonce, long unixTimestamp, String apiUrl,
                                     String requestBody, String signAuth, Class<?> responseClass,
                                     String ssoSignAuthToken, String ipAddress) {

        HttpEntity<String> httpEntity = prepareHttpEntityForAPI(requestBody, signAuth,
                ssoSignAuthToken, ipAddress);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Calling integration API at: {}", apiUrl);

        ResponseEntity<String> responseEntity = restUtils.callRestApiGetResponseEntity(
                HttpMethod.POST, apiUrl, httpEntity.getHeaders(), httpEntity.getBody(),
                ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR
        );

        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Complete response from integration API: {}", responseEntity);

        if (responseEntity.getStatusCode().is2xxSuccessful()) {
            String responseBody = responseEntity.getBody();

            if (responseBody == null) {
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "Empty response from vendor");
                throw new ValidationException(
                        ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
            }

            String decryptedResponse = encryptDecryptUtil.decryptAESGCM(
                    responseBody, propertiesConfig.getSsoResponseEncryptionKey().getBytes()
            );

            String createdSignAuth = hmacSignatureService.generateHmacSignature(
                    StringConstants.HTTP_SUCCESS, nonce, unixTimestamp, apiUrl, decryptedResponse,propertiesConfig.getSsoTokenClientId(),propertiesConfig.getSsoTokenClientSecret(),propertiesConfig.getSsoTokenClientKey()
            );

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

            return converter.convertJsonToObject(decryptedResponse, responseClass);
        } else {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                    "Error calling integration API at: {}. Status code: {}", apiUrl,
                    responseEntity.getStatusCode());
            throw new ValidationException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.NO_DATA_FOUND);
        }
    }

    private HttpEntity<String> prepareHttpEntityForAPI(String requestBody, String signAuth,
                                                       String ssoSignAuthToken, String ipAddress) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(StringConstants.CLIENT_ID, propertiesConfig.getSsoTokenClientId());
        headers.set(StringConstants.SIGN_AUTH, signAuth);

        if (ssoSignAuthToken != null) {
            headers.add(HttpHeaders.AUTHORIZATION, "Bearer " + ssoSignAuthToken);
            headers.add("user_ip", ipAddress);
        }

        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<String> httpEntity = new HttpEntity<>(requestBody, headers);

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "Prepared HttpEntity for API call: {}",
                httpEntity);

        return httpEntity;
    }


    private String getRemoteAddr(HttpServletRequest request) {
        String ipFromHeader = request.getHeader("X-FORWARDED-FOR");
        if (ipFromHeader != null && !ipFromHeader.isEmpty()) {
            return ipFromHeader;
        }
        return request.getRemoteAddr();
    }

}
