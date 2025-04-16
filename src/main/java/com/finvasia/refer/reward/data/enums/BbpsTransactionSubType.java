package com.finvasia.refer.reward.data.enums;

public enum BbpsTransactionSubType {
    INSURANCE,
    EDUCATION_FEES,
    HOSPITAL,
    HOUSING,
    CLUB;

    public static BbpsTransactionSubType fromString(String input) {
        if (input == null) return null;
        try {
            return BbpsTransactionSubType.valueOf(input.trim().toUpperCase().replace(" ", "_"));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
