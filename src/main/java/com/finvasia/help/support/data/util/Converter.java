package com.finvasia.help.support.data.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ExpectationFailedException;
import com.finvasia.common.exceptions.GenericException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.help.support.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.opencsv.bean.CsvToBeanBuilder;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.Reader;
import java.util.Base64;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class Converter {

    private ObjectMapper objectMapper;
    private LoggerUtils loggerUtils;

    public Converter(ObjectMapper objectMapper, LoggerUtils loggerUtils) {
        this.objectMapper = objectMapper;
        this.loggerUtils = loggerUtils;
    }


    public String inputStreamReaderToString(InputStream inputStream) {
        try {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, length);
            }
            byte[] imageData = outputStream.toByteArray();
            inputStream.close();
            outputStream.close();
            return Base64.getEncoder().encodeToString(imageData);
        } catch (Exception e) {

        }
        return null;
    }

    public boolean containsMatchingValue(int id, String[] matching) {
        for (String value : matching) {
            if (Integer.toString(id).equals(value)) {
                return true;
            }
        }
        return false;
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

    public <T> ResponseBO<T> convertResponseStringToSpecificTypeReference(String responseString,
        TypeReference<ResponseBO<T>> responseClass) {
        try {
            return objectMapper.readValue(responseString,
                responseClass);
        } catch (JsonProcessingException ex) {
            throw new ExpectationFailedException(
                ReferAndRewardDataServiceErrorMessageCodeEnum.JSON_PARSING_EXCEPTION);
        }
    }

    public <T> List<T> readCsv(Reader reader, Class<T> tClass) {
        return new CsvToBeanBuilder<T>(reader)
            .withType(tClass)
            .withIgnoreLeadingWhiteSpace(true)
            .build()
            .parse();
    }

}
