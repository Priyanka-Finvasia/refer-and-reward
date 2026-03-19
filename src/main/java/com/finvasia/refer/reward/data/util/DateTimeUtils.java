package com.finvasia.refer.reward.data.util;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class DateTimeUtils {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    static DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public DateTimeUtils(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig) {
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
    }

    public static LocalDateTime convertDateToLocalDate(String date, DateTimeFormatter formatter) {
        return LocalDateTime.parse(date, formatter);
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
            loggerUtils.printLogStatement(LogLevelEnum.INFO,"Current Date and Expiry Date :{} {}",currentDate,expiryDate);
            LocalDate current = convertDateTimeToLocalDate(currentDate.getTime());
            LocalDate expiry = convertDateTimeToLocalDate(expiryDate.getTime());

            long days = ChronoUnit.DAYS.between(current, expiry);
            loggerUtils.printLogStatement(LogLevelEnum.INFO,"Expired Day : {}",days);

            return Math.max(days,0);
        } catch (Exception exception) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.INFO,
                    "Failed to convert the date format :: {} ", exception);
            return 0;
        }
    }

    private LocalDate convertDateTimeToLocalDate(long time) {
        return  Instant.ofEpochMilli(time)
            .atZone(ZoneId.systemDefault())
            .toLocalDate();
    }

    public Date getExpireDateIfNull(Date createdOn) {
        try {

            LocalDate createdLocalDate = createdOn.toInstant().atZone(ZoneId.systemDefault()) .toLocalDate();

            LocalDate expiryLocalDate = createdLocalDate.plusDays(propertiesConfig.getRewardsExpiredMaxDay());

            Date expireDate = Date.from(expiryLocalDate.atStartOfDay(ZoneId.systemDefault()).toInstant());

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Expire Date : {}", expireDate);

            return expireDate;

        } catch (Exception exception) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.INFO, "Failed to convert the date format :: {} ", exception);
        }
        return null;
    }

    public String getFormatsDate(Date expireDate) {
        return sdf.format(expireDate);
    }

    public Date startOfMonth()
    {
        LocalDateTime now = LocalDateTime.now();
        Date startDate = Date.from(now.withDayOfMonth(1).with(LocalTime.MIN).atZone(ZoneId.systemDefault()).toInstant());
        return startDate;
    }
    public Date currentDate()
    {
        LocalDateTime now = LocalDateTime.now();
        Date endDate = Date.from(now.atZone(ZoneId.systemDefault()).toInstant());
        return endDate;
    }

    public String formatDateWithPattern(Date date, String pattern) {
        return DateTimeFormatter.ofPattern(pattern)
                .withZone(ZoneId.systemDefault())
                .format(date.toInstant());
    }


    public LocalDate toLocalDate(Date date) {
        return date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }
}
