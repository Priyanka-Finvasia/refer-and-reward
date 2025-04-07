package com.finvasia.refer.reward.data.util;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;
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
}
