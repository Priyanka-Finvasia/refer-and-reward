package com.finvasia.refer.reward.data.config;

import org.springframework.stereotype.Component;

@Component
public class StaticConfig {

    private boolean downTimeEnableForReferAndRewardFlag = false;

    public boolean isDownTimeEnableForReferAndRewardFlag() {
        return downTimeEnableForReferAndRewardFlag;
    }

    public void setDownTimeEnableForReferAndReward(boolean downTimeEnableForReferAndRewardFlag) {
        this.downTimeEnableForReferAndRewardFlag = downTimeEnableForReferAndRewardFlag;
    }

}