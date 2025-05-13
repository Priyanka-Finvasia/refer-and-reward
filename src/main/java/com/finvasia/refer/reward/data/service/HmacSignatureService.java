package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;

import java.util.Map;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

@Service
public class HmacSignatureService {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final RestUtils restUtils;
    private final EncryptDecryptUtil encryptDecryptUtil;
    private final Converter converterUtil;

    public HmacSignatureService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
                                RestUtils restUtils, EncryptDecryptUtil encryptDecryptUtil, Converter converterUtil) {
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.restUtils = restUtils;
        this.encryptDecryptUtil = encryptDecryptUtil;
        this.converterUtil = converterUtil;
    }

    public String generateHmacSignature(String httpMethod, String nonce, long timestamp, String requestUri, String payload, String clientId, String clientSecret, String clientKey) {
        try {

            String signature = createSignature(payload, requestUri, clientId, httpMethod, nonce,
                    timestamp, clientSecret);

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "signature:: {}", signature);

            String signAuth = String.join(":", clientKey, signature, nonce,
                    String.valueOf(timestamp));

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Sign Auth:: {}", signAuth);

            return signAuth;

        } catch (Exception e) {

            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                    "ERROR: unable to generate Hmac Signature due to {}", e);
            return null;

        }
    }

    public String createSignature(String payload, String requestUri, String clientId,
                                  String httpMethod, String nonce, long timestamp, String clientSecret) {
        try {
            String hashBody = payload.isEmpty() ? "" : hashPayload(payload);

            String encodedUri = URLEncoder.encode(requestUri, StandardCharsets.UTF_8)
                    .toLowerCase();

            String rawHmacString = String.join("|", clientId, httpMethod, encodedUri, nonce,
                    String.valueOf(timestamp), hashBody);

            return hmacSha256(rawHmacString, clientSecret);
        } catch (Exception e) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                    "ERROR: unable to create Signature due to {}", e);
            return null;
        }
    }

    private String hashPayload(String payload) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance(StringConstants.SHA_256);
        byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(hash);
    }

    private String hmacSha256(String data, String key) {
        try {
            Mac sha256Hmac = Mac.getInstance(StringConstants.HMAC_SHA_256);
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8),
                    StringConstants.HMAC_SHA_256);
            sha256Hmac.init(secretKey);
            byte[] hash = sha256Hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                    "ERROR: unable to create hmac Sha256 due to {}", e);
            return null;
        }
    }

    public String getAccessToken(String signAuth) {

        String clientId = propertiesConfig.getSsoTokenClientId();

        HttpHeaders headers = new HttpHeaders();
        headers.set(StringConstants.CLIENT_ID, clientId);
        headers.set(StringConstants.SIGN_AUTH, signAuth);

        HttpEntity<String> entity = new HttpEntity<>(headers);

        String response = restUtils.callRestApi(HttpMethod.POST, propertiesConfig.getSsoAccessTokenApiUrl(), headers, entity,
                ReferAndRewardDataServiceErrorMessageCodeEnum.INTERNAL_SERVICE_ERROR);

        String decryptedData = encryptDecryptUtil.decryptAESGCM(response, propertiesConfig.getSsoResponseEncryptionKey().getBytes());
        Map<String, Object> responseMap = converterUtil.convertStringToJson(decryptedData);

        Map<String, Object> dataMap = (Map<String, Object>) responseMap.get("Data");

        return (String) dataMap.get(StringConstants.ACCESS_TOKEN);
    }

    public HttpHeaders preparedHeader(String signAuth, String accessToken) {

        HttpHeaders httpHeaders = new HttpHeaders();

        httpHeaders.set(StringConstants.CLIENT_ID, propertiesConfig.getSsoTokenClientId());

        httpHeaders.set(StringConstants.SIGN_AUTH, signAuth);

        httpHeaders.set(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
        return httpHeaders;
    }
}
