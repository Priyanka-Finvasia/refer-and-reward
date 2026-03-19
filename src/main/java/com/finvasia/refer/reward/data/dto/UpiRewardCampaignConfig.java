package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class UpiRewardCampaignConfig {

    @JsonProperty("campaign")
    private String campaign;
    @JsonProperty("minimum_eligible_amount")
    private int minimumEligibleAmount;
    @JsonProperty("daily_reward_cap")
    private int dailyRewardCap;
    @JsonProperty("reward_milestones")
    private List<RewardMilestone> rewardMilestones;

}
