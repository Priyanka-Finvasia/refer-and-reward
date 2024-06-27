package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Service;

@Service
public class HmacSignatureService {

    private final PropertiesConfig propertiesConfig;

    private final LoggerUtils loggerUtils;
    private static final SecureRandom secureRandom = new SecureRandom(); // SecureRandom is preferred over Random
    private static final Base64.Encoder base64Encoder = Base64.getUrlEncoder(); // base64 encoding without padding

    public HmacSignatureService(PropertiesConfig propertiesConfig, LoggerUtils loggerUtils) {
        this.propertiesConfig = propertiesConfig;
        this.loggerUtils = loggerUtils;
    }

    public String createHmacRequestSignatureGeneration(String body, String requestUri,
        String clientId, String httpMethod) {
        try {
            // Step 1: Calculate request timestamp
            long timestamp = Instant.now().getEpochSecond();

            // Step 2: Hash request payload
            String hashBody = hashRequestPayload(body);
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Hashed payload: {0}", hashBody);

            // Step 3: Encode Request URI
            String encodedUri = URLEncoder.encode(requestUri, StandardCharsets.UTF_8.toString())
                .toLowerCase();
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Encoded URI: {0}", encodedUri);

            // Step 4: Build raw HMAC string
            String rawHmacString = String.join("|", clientId, httpMethod, encodedUri, NONCE,
                String.valueOf(timestamp), hashBody);
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Raw HMAC string: {0}", rawHmacString);

            // Step 5: Generate HMAC-SHA256 signature
            String signature = generateHMACSHA256Signature(rawHmacString,
                propertiesConfig.getClientSecret());
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Generated signature: {0}", signature);

            // Step 6: Prepare sign_auth value
            String signAuthHeader = String.join(":", propertiesConfig.getClientSecret(), signature,
                null, String.valueOf(timestamp));
            loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Authorization header (sign_auth): {0}", signAuthHeader);

            // Here you would send the request with the Authorization header "sign_auth"
            return signAuthHeader;
        } catch (Exception e) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                "ERROR: unable to Hmac request signature due to {}", e);
        }
        return null;
    }

    private String hashRequestPayload(String payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            return base64Encoder.encodeToString(hash);
        } catch (Exception e) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                "ERROR: unable to hash request payload due to {}", e);
        }
        return null;
    }

    private String generateHMACSHA256Signature(String data, String secret) {
        try {
            Mac hmacSha256 = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256");
            hmacSha256.init(secretKey);
            byte[] hmac = hmacSha256.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return base64Encoder.encodeToString(hmac);
        } catch (Exception e) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                "ERROR: unable to generate HMAC SHA256 signature due to {}", e);
        }
        return null;
    }

}
