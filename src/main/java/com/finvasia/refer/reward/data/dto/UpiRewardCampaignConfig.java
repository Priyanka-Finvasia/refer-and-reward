package com.finvasia.refer.reward.data.dto;

import jakarta.annotation.PostConstruct;
import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Data
public class UpiRewardCampaignConfig {

    private String campaign;
    private Integer minimumEligibleAmount;
    private Integer dailyRewardCap;
    private List<RewardMilestone> rewardMilestones;

    private Map<String, RewardMilestone> milestoneMap;

    @PostConstruct
    public void init() {
        if (rewardMilestones != null) {
            milestoneMap = rewardMilestones.stream().collect(Collectors.toMap(RewardMilestone::getId, m -> m));
        }
    }

    public RewardMilestone getMilestoneById(String id) {
        return milestoneMap != null ? milestoneMap.get(id) : null;
    }
}
