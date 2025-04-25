package com.finvasia.refer.reward.data.enums;

public enum WebEngageEventType {
    ONBOARDING("Onboarding"),
    SA_AGGREGATOR("SA_Aggregator"),
    FULL_KYC_COMPLETION("Full_KYC_Completion");

    private final String value;

    WebEngageEventType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static WebEngageEventType fromString(String eventType) {
        for (WebEngageEventType type : WebEngageEventType.values()) {
            if (type.value.equalsIgnoreCase(eventType)) {
                return type;
            }
        }
        return null;
    }
}
