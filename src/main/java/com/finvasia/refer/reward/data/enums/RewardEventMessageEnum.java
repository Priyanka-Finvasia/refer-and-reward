package com.finvasia.refer.reward.data.enums;

public enum RewardEventMessageEnum {

    SA_AGGREGATOR("SA"),
    FULL_KYC_COMPLETION("FKYC");

    private final String value;

    RewardEventMessageEnum(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static RewardEventMessageEnum fromString(String eventType) {
        for (RewardEventMessageEnum type : RewardEventMessageEnum.values()) {
            if (type.value.equalsIgnoreCase(eventType)) {
                return type;
            }
        }
        return null;
    }
}
