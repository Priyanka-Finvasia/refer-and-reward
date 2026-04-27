package com.finvasia.refer.reward.data.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.enums.RewardTypeEnum;
import com.finvasia.common.exceptions.GenericException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import jakarta.servlet.http.HttpServletRequest;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class Converter {

    private final ObjectMapper objectMapper;
    private final LoggerUtils loggerUtils;
    private final Gson gson;

    public Converter(ObjectMapper objectMapper, LoggerUtils loggerUtils, Gson gson) {
        super();
        this.objectMapper = objectMapper;
        this.loggerUtils = loggerUtils;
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
        Date date;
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

        LocalDateTime currentDateTime = LocalDateTime.now();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("ddMMMyyyy");

        return currentDateTime.format(formatter);
    }

    public String getUserIpAddress(HttpServletRequest httpServletRequest) {
        String ip = httpServletRequest.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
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


    public Map<String, Object> convertStringToJson(String decodedString) {
        try {
            return gson.fromJson(decodedString, new TypeToken<Map<String, Object>>() {
            }.getType());
        } catch (Exception exception) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                    "Exception occurred while converting String to Object \nException: {}  content: {}",
                    exception.getMessage(), decodedString);
            throw new GenericException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.JSON_PARSING_EXCEPTION);
        }
    }

    public <T> T convertGsonToObject(String content, Class<T> type) {
        try {
            return gson.fromJson(content, type);
        } catch (Exception exception) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                    "Exception occurred while converting String to Object \nException: {}  content: {}  class: {}",
                    exception.getMessage(), content, type.getName());
            throw new GenericException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.JSON_PARSING_EXCEPTION);
        }
    }

    public int calculateScoreWithRewards(int score) {
        int extraPercentage = getExtraRewardPercentage(score);
        return score + (score * extraPercentage / 100);
    }

    public int getExtraRewardPercentage(int score) {
        if (score < 1 || score > 100) return 0;
        return ((score - 1) / 10 + 1) * 10;
    }

    public boolean isPointReward(String rewardType) {
        return !StringUtils.hasText(rewardType) || Constants.StringConstants.POINT.equalsIgnoreCase(rewardType);
    }

    public boolean isGoldReward(String rewardType) {
        return RewardTypeEnum.DIGIGOLD.name().equalsIgnoreCase(rewardType);
    }

    public BigDecimal formatDecimal(BigDecimal value, int scale) {
        return value == null ? BigDecimal.ZERO : value.setScale(scale, RoundingMode.HALF_UP);
    }

}

