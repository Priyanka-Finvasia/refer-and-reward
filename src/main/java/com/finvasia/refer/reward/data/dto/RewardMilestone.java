package com.finvasia.refer.reward.data.dto;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class RewardMilestone {

    private String id;
    private Integer transactionNumber;
    private String scope;
    private Integer rewardBoost;
    private Integer maxTrigger;
    private Integer minAmount;
    private Integer p2PCount;
    private Integer p2MCount;
    private List<String> days;
    private Boolean isStreak;

}
