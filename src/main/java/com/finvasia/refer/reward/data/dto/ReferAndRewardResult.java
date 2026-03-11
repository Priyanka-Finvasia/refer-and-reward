package com.finvasia.refer.reward.data.dto;

import com.finvasia.common.dto.reward.RewardEventResponse;
import com.finvasia.nbdb.entity.ReferAndReward;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ReferAndRewardResult {
    private ReferAndReward referAndReward;
    private RewardEventResponse eligibilityResponse;
}