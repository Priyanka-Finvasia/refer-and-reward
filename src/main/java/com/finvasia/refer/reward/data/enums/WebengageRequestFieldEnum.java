package com.finvasia.refer.reward.data.enums;

import lombok.Getter;

@Getter
public enum WebengageRequestFieldEnum {

    TRIGGER_CRITERIA("Trigger Criteria"),
    TYPE("Type"),
    AMOUNT("Amount"),
    EXPIRY("Expiry"),
    REWARD_BOOSTS_AVAILABLE("Reward Boosts Available"),
    REWARD_CASHBACK_AVAILABLE("Reward Cashback Available"),
    REWARD_CASHBACK_UTILISED("Reward Cashback Utilised"),
    REWARD_BOOSTS_UTILISED("Reward Boosts Utilised"),
    BOOSTS_AVAILABLE("bootAvailable"),
    BOOSTS_UTILISED("bootUtilised"),
    CASHBACK_AVAILABLE("cashAvailable"),
    CASHBACK_UTILISED("cashUtilised");

    private final String fieldName;

    WebengageRequestFieldEnum(String fieldName) {
        this.fieldName = fieldName;
    }

}