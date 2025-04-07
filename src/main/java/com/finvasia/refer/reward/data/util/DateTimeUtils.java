package com.finvasia.refer.reward.data.util;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

@Component
public class DateTimeUtils {

    public static boolean isExpiredRewards(Date currentDate, Date expiryDate) {
        if (expiryDate == null) {
            throw new IllegalArgumentException("Expiry date cannot be null");
        }
        return currentDate.after(expiryDate);
    }

    public static long getRemainingDays(Date accrualDate, Date expiryDate) {

        if (accrualDate == null || expiryDate == null) {
            return 0;
        }
        try {
            long diffInMillis = expiryDate.getTime() - accrualDate.getTime();
            return Math.max(TimeUnit.MILLISECONDS.toDays(diffInMillis), 0);
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }



    public static Date getExpireDateIfNull(Date createdOn, LoggerUtils loggerUtils) {
        try {

            LocalDate createdLocalDate = createdOn.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
            LocalDate expiryLocalDate = createdLocalDate.plusYears(1);

             Date expireDate = Date.from(expiryLocalDate.atStartOfDay(ZoneId.systemDefault()).toInstant());

            loggerUtils.printLogStatement(LogLevelEnum.INFO,"expire Date format is : {}",expireDate);

            return expireDate;

        } catch (Exception exception) {
            loggerUtils.printExceptionLogStatement(
                LogLevelEnum.INFO,
                "Failed to convert the date format :: {} ",
                exception
            );
        }
        return null;
    }


    public static String getFormateDate(Date expireDate) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        return sdf.format(expireDate);
    }
}
