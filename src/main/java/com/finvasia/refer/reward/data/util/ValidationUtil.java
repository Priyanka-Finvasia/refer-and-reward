package com.finvasia.refer.reward.data.util;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
@Component
@RequiredArgsConstructor
public class ValidationUtil {
    private final LoggerUtils loggerUtils;

    public void validateTransactionHistoryRequestData(
        TransactionHistoryRequest transactionHistoryRequest) {

        if (Objects.isNull(transactionHistoryRequest)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO,"Empty Request ::");
            return;
        }
        if (StringUtils.hasText(transactionHistoryRequest.getStartDate())) {

            String startDate = transactionHistoryRequest.getStartDate();

            loggerUtils.printLogStatement(LogLevelEnum.INFO,"start Date :: {}",startDate);

            DateTimeUtils.isDateValid(startDate);
        }
        if (StringUtils.hasText(transactionHistoryRequest.getEndDate())) {

            String endDate = transactionHistoryRequest.getStartDate();

            loggerUtils.printLogStatement(LogLevelEnum.INFO,"end Date :: {}",endDate);

            DateTimeUtils.isDateValid(endDate);
        }
        if (StringUtils.hasText(transactionHistoryRequest.getPageSize())) {

            if (StringUtils.hasText(transactionHistoryRequest.getPageSize())) {

                String pageSize = transactionHistoryRequest.getPageSize();

                loggerUtils.printLogStatement(LogLevelEnum.INFO,"page size :: {}",pageSize);

                validatePageSizeAndPageNumber(transactionHistoryRequest.getPageSize(),"page size");

            }else{
                loggerUtils.printLogStatement(LogLevelEnum.INFO,"page size ::");
            }

        }
        if (StringUtils.hasText(transactionHistoryRequest.getPageNumber())) {

            if (StringUtils.hasText(transactionHistoryRequest.getPageNumber())) {

                String pageNumber = transactionHistoryRequest.getPageNumber();

                loggerUtils.printLogStatement(LogLevelEnum.INFO,"page number :: {}",pageNumber);

                validatePageSizeAndPageNumber(pageNumber,"page number");
            }else{
                loggerUtils.printLogStatement(LogLevelEnum.INFO,"page number ::");
            }

        }
    }

    private void validatePageSizeAndPageNumber(String pageSize, String numberType) {
        Pattern pattern = Pattern.compile("^\\d+$");
        Matcher matcher = pattern.matcher(pageSize);
        if (!matcher.matches()) {
            throw new ValidationException("Invalid page size : "+numberType+" should be numeric");
        }
    }
}
