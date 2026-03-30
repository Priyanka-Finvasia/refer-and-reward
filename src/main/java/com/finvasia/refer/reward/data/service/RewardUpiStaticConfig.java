package com.finvasia.refer.reward.data.service;

import java.time.DayOfWeek;
import java.util.Set;

public class RewardUpiStaticConfig {

    public static final Set<DayOfWeek> WEEKDAYS = Set.of(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY
    );
}
