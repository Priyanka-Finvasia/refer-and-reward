package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.util.Map;

@Data
public class RewardMessageConfig {

    @JsonProperty("reward_message")
    private Map<String, Map<String, RewardMessage>> rewardMessage;

}