package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Service;

@Service
public class HmacSignatureService {

    private final LoggerUtils loggerUtils;

    public HmacSignatureService(LoggerUtils loggerUtils) {
        this.loggerUtils = loggerUtils;
    }

    public String generateHmacSignature(String clientId, String clientSecret, String clientKey,
        String httpMethod, String nonce, long timestamp, String requestUri, String payload) {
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

            // Step 2: Encode request URI
            String encodedUri = URLEncoder.encode(requestUri, StandardCharsets.UTF_8.toString())
                .toLowerCase();
            // Step 3: Build raw HMAC string
            String rawHmacString = String.join("|", clientId, httpMethod, encodedUri, nonce,
                String.valueOf(timestamp), hashBody);

            // Step 4: Hash raw HMAC string using HMAC-SHA256 and encode using Base64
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

}
