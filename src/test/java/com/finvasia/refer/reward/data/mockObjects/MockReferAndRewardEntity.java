package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.nbdb.entity.ReferAndReward;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class MockReferAndRewardEntity {

    public Optional<List<ReferAndReward>> getReferAndReward() {
        return Optional.ofNullable(Collections.singletonList(ReferAndReward.builder().build()));
    }

    public Optional<List<ReferAndReward>> getReferAndRewardWithData() {
        return Optional.ofNullable(null);
    }

}
