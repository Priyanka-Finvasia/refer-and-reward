package com.finvasia.refer.reward.data.util;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import org.springframework.stereotype.Component;

@Component
public class DateTimeUtils {

    public static boolean isExpiredRewards(Date currentDate, Date expiryDate) {
        if (expiryDate == null) {
            throw new IllegalArgumentException("Expiry date cannot be null");
        }
        return currentDate.after(expiryDate);
    }
    public static long getRemainingDays(Date accuralDate, Date expiredDate) {
        LocalDate fromLocalDate = accuralDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate toLocalDate = expiredDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        return Math.max(ChronoUnit.DAYS.between(fromLocalDate, toLocalDate), 0);
    }
}
