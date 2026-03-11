package com.finvasia.refer.reward.data.enums;

public enum CoinTransactionType {
    BURN("Burn"),
    EARN("Earn");

    private final String value;

    CoinTransactionType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static CoinTransactionType fromString(String eventType) {
        for (CoinTransactionType type : CoinTransactionType.values()) {
            if (type.value.equalsIgnoreCase(eventType)) {
                return type;
            }
        }
        return null;
    }
}
