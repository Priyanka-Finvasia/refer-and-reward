package com.finvasia.refer.reward.data.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum WebengageRequestFieldEnum {

    TRIGGER_CRITERIA("Trigger Criteria"),
    TYPE("Type"),
    AMOUNT("Amount"),
    EXPIRY("Expiry"),
    REWARD_BOOSTS_AVAILABLE("Reward Boosts Available"),
    REWARD_CASHBACK_AVAILABLE("Reward Cashback Available"),
    REWARD_CASHBACK_UTILISED("Reward Cashback Utilised"),
    REWARD_BOOSTS_UTILISED("Reward Boosts Utilised");

    private final String fieldName;

}