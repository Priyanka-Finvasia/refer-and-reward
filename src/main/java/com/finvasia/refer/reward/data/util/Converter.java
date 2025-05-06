package com.finvasia.refer.reward.data.util;

import static com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum.HMAC_EXCEPTION_SIGNATURE;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.GenericException;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class Converter {

    private final ObjectMapper objectMapper;
    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final Gson gson;
    public Converter(ObjectMapper objectMapper, LoggerUtils loggerUtils,
        PropertiesConfig propertiesConfig, Gson gson) {
        super();
        this.objectMapper = objectMapper;
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.gson = gson;
    }

    public <T> T convertJsonToObject(String content, Class<T> type) {
        try {
            return objectMapper.readValue(content, type);
        } catch (JsonProcessingException exception) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                    "Exception occurred while converting String to Object \nException: {}  content: {}  class: {}",
                    exception.getMessage(), content, type.getName());
            throw new GenericException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.JSON_PARSING_EXCEPTION);
        }
    }

    public Date convertRewardReferDate(String dateString) {
        SimpleDateFormat formatter = new SimpleDateFormat("ddMMMyyyy");
        Date date = null;
        try {
            date = formatter.parse(dateString);
            return date;
        } catch (ParseException e) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                    "ERROR: unable to parse date format as Date");
            return null;
        }
    }

    public String convertJsonToObject(Object content) {
        try {
            return objectMapper.writeValueAsString(content);
        } catch (JsonProcessingException exception) {
            throw new GenericException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.JSON_PARSING_EXCEPTION);
        }
    }

    public String currentDate() {
        // Get the current date and time
        LocalDateTime currentDateTime = LocalDateTime.now();

        // Define the desired date format
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("ddMMMyyyy");

        // Format the current date and time
        return currentDateTime.format(formatter);
    }


    public String getHmaSHA256(String rawHmaString, String referAndRewardClientSecret) {
        try {
            Mac sha256Hmac = Mac.getInstance(StringConstants.HMAC_SHA_256);
            SecretKeySpec secretKey = new SecretKeySpec(referAndRewardClientSecret.getBytes(StandardCharsets.UTF_8),
                StringConstants.HMAC_SHA_256);
            sha256Hmac.init(secretKey);
            byte[] hash = sha256Hmac.doFinal(rawHmaString.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                "ERROR: unable to hmacSha256  due to {}", e);
        }
        return null;
    }

    public String getUserIpAddrress(HttpServletRequest httpServletRequest) {
            String ip = httpServletRequest.getHeader("X-Forwarded-For");
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // In case of multiple IPs, first is client
                return ip.split(",")[0].trim();
            }
            ip = httpServletRequest.getHeader("Proxy-Client-IP");
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                return ip;
            }
            ip = httpServletRequest.getHeader("WL-Proxy-Client-IP");
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                return ip;
            }
            return httpServletRequest.getRemoteAddr();
        }

    public String generateHmacSignature(String payload, String requestUri, String methodType) {

        String nonce = UUID.randomUUID().toString();
        long timestamp = Instant.now().getEpochSecond();

        try {

            String hashBody = StringUtils.hasText(payload) ? payload : "";

            String encodedUri = URLEncoder.encode(requestUri, StandardCharsets.UTF_8.toString()).toLowerCase();

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Encoded Request URI: {}", encodedUri);

                String rawHmaString = String.join("|", propertiesConfig.getSsoTokenClientId(), methodType, encodedUri, nonce, String.valueOf(timestamp), hashBody);

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "HMAC Raw String: {}", rawHmaString);

            String signature = getHmaSHA256(rawHmaString, propertiesConfig.getSsoTokenClientSecret());
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Signature: {}", signature);

            String signAuth = String.join(":", propertiesConfig.getSsoTokenClientKey(), signature,
                nonce, String.valueOf(timestamp));
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Sign Auth: {}", signAuth);

            return signAuth;

        } catch (Exception exception) {
            throw new ValidationException(HMAC_EXCEPTION_SIGNATURE);
        }
    }

    public Map<String, Object> convertStringToJson(String decodedString) {
       return gson.fromJson(decodedString, new TypeToken<Map<String, Object>>() {}.getType());
    }
}

