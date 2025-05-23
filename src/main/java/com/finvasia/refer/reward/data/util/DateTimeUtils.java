package com.finvasia.refer.reward.data.util;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;

import com.finvasia.refer.reward.data.config.PropertiesConfig;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class DateTimeUtils {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    static SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    static DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public DateTimeUtils(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig) {
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
    }

    public static LocalDateTime convertDateToLocalDate(String date, DateTimeFormatter formatter) {
        return LocalDateTime.parse(date, formatter);
    }

    public static String convertTimeStampToLocalDateTime(long timestamp) {
        return sdf.format(new Date(timestamp));
    }

    public static String convertStringDateToTimeStamp(String startDate) {
        try {
            if (StringUtils.hasText(startDate)) {
                Date date = sdf.parse(startDate);
                return String.valueOf(date.getTime());
            }
            return null;
        } catch (ParseException e) {
            return null;
        }
    }

    public static void isDateValid(String startDate) {
        try {
            LocalDate.parse(startDate, formatter);
        } catch (Exception exception) {
            throw new ValidationException("Invalid date format : date format should be  yyyy-MM-dd");
        }
    }


    public static Date toStartOfDay(String date) {
        LocalDate startLocalDate = LocalDate.parse(date, formatter);
        return Date.from(startLocalDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    public static Date toEndOfDay(String date) {
        LocalDate endDate = LocalDate.parse(date, formatter);
        return Date.from(endDate.atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toInstant());
    }

    public boolean isExpiredRewards(Date currentDate, Date expiryDate) {

        if (Objects.nonNull(expiryDate)) {
            return currentDate.after(expiryDate);
        }
        return false;
    }

    public long getRemainingDays(Date currentDate, Date expiryDate) {

        if (Objects.isNull(expiryDate)) {
            return 0;
        }
        try {
            long diffInMillis = expiryDate.getTime() - currentDate.getTime();
            return Math.max(TimeUnit.MILLISECONDS.toDays(diffInMillis), 0);
        } catch (Exception exception) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.INFO,
                    "Failed to convert the date format :: {} ", exception);
            return 0;
        }
    }

    public Date getExpireDateIfNull(Date createdOn) {
        try {

            LocalDate createdLocalDate = createdOn.toInstant().atZone(ZoneId.systemDefault()) .toLocalDate();

            LocalDate expiryLocalDate = createdLocalDate.plusDays(Integer.parseInt(propertiesConfig.getRewardsExpiredMaxDay()));

            Date expireDate = Date.from(expiryLocalDate.atStartOfDay(ZoneId.systemDefault()).toInstant());

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Expire Date : {}", expireDate);

            return expireDate;

        } catch (Exception exception) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.INFO,
                    "Failed to convert the date format :: {} ", exception);
        }
        return null;
    }

    public String getFormatsDate(Date expireDate) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        return sdf.format(expireDate);
    }
}
