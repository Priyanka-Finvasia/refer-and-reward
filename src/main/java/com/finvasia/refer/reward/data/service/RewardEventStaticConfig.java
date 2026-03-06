package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.BankingRewardEnum;
import com.finvasia.common.enums.OnboardingRewardEnum;
import com.finvasia.common.enums.TpapRewardEnum;
import com.finvasia.refer.reward.data.enums.RewardEventMessageEnum;
import com.finvasia.refer.reward.data.enums.WebEngageEventType;

import java.util.Map;
import java.util.Set;

public class RewardEventStaticConfig {
    public static final Set<String> BANKING_EVENTS = Set.of(
            BankingRewardEnum.BANK_TRANSFER.getValue().toUpperCase(),
            BankingRewardEnum.PAYEE_ADDITION.getValue().toUpperCase(),
            BankingRewardEnum.FD_CREATE.getValue().toUpperCase()
    );

    public static final Map<String, String> EVENT_MESSAGE_MAP = Map.of(
            WebEngageEventType.SA_AGGREGATOR.getValue().toUpperCase(),
            RewardEventMessageEnum.SA_AGGREGATOR.getValue(),

            WebEngageEventType.FULL_KYC_COMPLETION.getValue().toUpperCase(),
            RewardEventMessageEnum.FULL_KYC_COMPLETION.getValue(),

            OnboardingRewardEnum.ALL_IN_ONE_ACCOUNT_OPEN.getValue().toUpperCase(),
            WebEngageEventType.ONBOARDING.getValue().toLowerCase(),

            TpapRewardEnum.UPI.getValue().toUpperCase(),
            TpapRewardEnum.UPI.getMessageId(),

            TpapRewardEnum.RUPAY_CC.getValue().toUpperCase(),
            TpapRewardEnum.RUPAY_CC.getMessageId(),

            TpapRewardEnum.UPI_REGISTRATION.getValue().toUpperCase(),
            TpapRewardEnum.UPI_REGISTRATION.getMessageId(),

            TpapRewardEnum.P2M.getValue().toUpperCase(),
            TpapRewardEnum.P2M.getMessageId(),

            TpapRewardEnum.P2P.getValue().toUpperCase(),
            TpapRewardEnum.P2P.getMessageId()
    );

    public static final Set<String> ALLOWED_EVENTS = Set.of(TpapRewardEnum.UPI.getValue(),
            TpapRewardEnum.UPI_REGISTRATION.getValue(),
            TpapRewardEnum.RUPAY_CC.getValue(),
            OnboardingRewardEnum.ONBOARDING.getValue(),
            BankingRewardEnum.FD_CREATE.getValue());
}
