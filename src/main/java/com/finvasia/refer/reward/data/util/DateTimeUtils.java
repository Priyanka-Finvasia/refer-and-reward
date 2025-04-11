package com.finvasia.refer.reward.data.util;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

@Component
public class DateTimeUtils {

    private final LoggerUtils loggerUtils;

    public DateTimeUtils(LoggerUtils loggerUtils) {
        this.loggerUtils = loggerUtils;
    }

    public boolean isExpiredRewards(Date currentDate, Date expiryDate) {
        if (Objects.nonNull(expiryDate)) {
            return currentDate.after(expiryDate);
        }
        return false;
    }

    public long getRemainingDays(Date currentDate, Date expiryDate) {
        if (Objects.nonNull(expiryDate)) {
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

    public Date getExpireDateIfNull(Date createdOn, LoggerUtils loggerUtils,
        String rewardsExpiredMaxDay) {
        try {
            LocalDate createdLocalDate = createdOn.toInstant().atZone(ZoneId.systemDefault())
                .toLocalDate();
            LocalDate expiryLocalDate = createdLocalDate.plusDays(
                Integer.parseInt(rewardsExpiredMaxDay));
            Date expireDate = Date.from(
                expiryLocalDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Expire Date : {}", expireDate);
            return expireDate;
        } catch (Exception exception) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.INFO,
                "Failed to convert the date format :: {} ", exception);
        }
        return null;
    }

    public String getFormateDate(Date expireDate) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        return sdf.format(expireDate);
    }
}