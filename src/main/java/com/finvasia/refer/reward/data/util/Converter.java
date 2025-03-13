package com.finvasia.refer.reward.data.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.GenericException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import org.springframework.stereotype.Component;

@Component
public class Converter {

    private final ObjectMapper objectMapper;
    private final LoggerUtils loggerUtils;

    public Converter(ObjectMapper objectMapper, LoggerUtils loggerUtils) {
        super();
        this.objectMapper = objectMapper;
        this.loggerUtils = loggerUtils;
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


    public JsonNode getJalue(String decryptedResponse){
        try {
            return  objectMapper.readTree(decryptedResponse);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

    }

}

