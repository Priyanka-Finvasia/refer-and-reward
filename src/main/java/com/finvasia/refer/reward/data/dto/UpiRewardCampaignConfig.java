package com.finvasia.refer.reward.data.dto;

import lombok.Data;
import java.util.List;

@Data
public class UpiRewardCampaignConfig {

    private String campaign;
    private Integer minimumEligibleAmount;
    private Integer dailyRewardCap;
    private List<RewardMilestone> rewardMilestones;

}
