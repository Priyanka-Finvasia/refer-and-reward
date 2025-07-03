package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.nbdb.entity.ReferAndReward;

import java.util.List;
import java.util.Optional;

public class MockReferAndRewardEntity {

    public Optional<ReferAndReward> getReferAndReward() {
        return Optional.ofNullable(ReferAndReward.builder().build());
    }

    public Optional<ReferAndReward> getReferAndRewardWithData() {
        return Optional.ofNullable(null);
    }

}
