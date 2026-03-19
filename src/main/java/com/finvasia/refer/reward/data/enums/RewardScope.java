package com.finvasia.refer.reward.data.enums;

public enum RewardScope {

    ONETIME, MONTHLY, DAILY, WEEKLY;

    public static RewardScope from(String value) {
        try {
            return RewardScope.valueOf(value.toUpperCase());
        } catch (Exception e) {
            return null;
        }
    }
}