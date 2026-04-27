package com.finvasia.refer.reward.data.util;

import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.RewardMessage;
import com.finvasia.refer.reward.data.dto.RewardMessageConfig;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Component
public class MessageUtility {

    private final RewardMessageConfig referAndRewardMessage;

    public MessageUtility(RewardMessageConfig referAndRewardMessage) {
        this.referAndRewardMessage = referAndRewardMessage;
    }

    public String getEligibleMessage(BigDecimal denomination, String message) {
        String currencyValue = Objects.nonNull(denomination) ? String.valueOf(denomination.setScale(0, RoundingMode.DOWN)) : "0";
        return message.contains(Constants.StringConstants.POINT_KEY) ? message.replace(Constants.StringConstants.POINT_KEY,currencyValue) : message;
    }

    public RewardMessage getEligibilityMessage(String rewardMessageId, String rewardType) {
        return referAndRewardMessage.getRewardMessage().get(rewardMessageId).get(rewardType);
    }

    public String defaultMessage(String rewardType) {
        return referAndRewardMessage.getRewardMessage().get("default").get(rewardType).getMessage();
    }
}
