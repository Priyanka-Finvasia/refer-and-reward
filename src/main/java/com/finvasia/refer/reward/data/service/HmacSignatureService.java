package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Service;

@Service
public class HmacSignatureService {

    private final PropertiesConfig propertiesConfig;
    private final LoggerUtils loggerUtils;
    private static final Base64.Encoder base64Encoder = Base64.getUrlEncoder();

    public HmacSignatureService(PropertiesConfig propertiesConfig, LoggerUtils loggerUtils) {
        this.propertiesConfig = propertiesConfig;
        this.loggerUtils = loggerUtils;
    }

    public String createHmacRequestSignatureGeneration(String body, String requestUri,
        String clientId, String httpMethod, String nonce) {
        try {
            // Get the current time as an Instant
            Instant now = Instant.now();
            // Convert the Instant to epoch milliseconds
            long timestamp = now.toEpochMilli();

            // Step 2: Hash request payload
            String hashBody = body.isEmpty() ? "" : hashRequestPayload(body);
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Hashed payload: {}", hashBody);

            // Step 3: Encode Request URI
            String encodedUri = URLEncoder.encode(requestUri, StandardCharsets.UTF_8.toString())
                .toLowerCase();
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Encoded URI: {}", encodedUri);

            // Step 4: Build raw HMAC string
            String rawHmacString = String.join("|", clientId, httpMethod, encodedUri, nonce,
                String.valueOf(timestamp), hashBody);
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Raw HMAC string: {}", rawHmacString);

            // Step 5: Generate HMAC-SHA256 signature
            String signature = generateHMACSHA256Signature(rawHmacString,
                propertiesConfig.getClientSecret());
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Generated signature: {}", signature);

            // Step 6: Prepare sign_auth value
            String signAuthHeader = String.join(":", propertiesConfig.getClientSecret(), signature,
                nonce, String.valueOf(timestamp));
            loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Authorization header (sign_auth): {}", signAuthHeader);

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
