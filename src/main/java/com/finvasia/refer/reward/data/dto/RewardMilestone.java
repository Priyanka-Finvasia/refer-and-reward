package com.finvasia.refer.reward.data.dto;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.finvasia.refer.reward.data.enums.RewardScope;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class RewardMilestone {

    private String id;
    @JsonProperty("transaction_number")
    private Integer transactionNumber;
    private RewardScope scope;
    @JsonProperty("reward_boost")
    private Integer rewardBoost;
    @JsonProperty("max_trigger")
    private Integer maxTrigger;
    @JsonProperty("min_amount")
    private Integer minAmount;
    @JsonProperty("p2p_count")
    private Integer p2pCount;
    @JsonProperty("p2m_count")
    private Integer p2mCount;
    private List<String> days;
    @JsonProperty("is_streak")
    private Boolean isStreak;
    private Boolean active;

}
