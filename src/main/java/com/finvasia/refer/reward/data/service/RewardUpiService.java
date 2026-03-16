package com.finvasia.refer.reward.data.service;

import com.finvasia.common.dto.reward.RewardEventResponse;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.RewardMessage;
import com.finvasia.refer.reward.data.dto.RewardMessageConfig;
import com.finvasia.refer.reward.data.dto.RewardMessageDetailDTO;
import com.finvasia.refer.reward.data.dto.RewardMilestone;
import com.finvasia.refer.reward.data.dto.UpiRewardCampaignConfig;
import com.finvasia.refer.reward.data.model.Reward;
import com.finvasia.refer.reward.data.util.Converter;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RewardUpiService {

    private final Converter convertUtils;
    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final ReferAndRewardRepository referAndRewardRepository;
    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;
    private final UpiRewardCampaignConfig upiRewardCampaignConfig;
    private final Map<String, RewardMessageConfig> referAndRewardMessage;
    Map<String, RewardMessage> messages = null;

    public RewardUpiService(ReferAndRewardRepository referAndRewardRepository, LoggerUtils loggerUtils, PropertiesConfig propertiesConfig, Converter convertUtils, RewardTransactionDetailRepository rewardTransactionDetailRepository, UpiRewardCampaignConfig upiRewardCampaignConfig, Map<String, RewardMessageConfig> referAndRewardMessage) {
        this.referAndRewardRepository = referAndRewardRepository;
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.convertUtils = convertUtils;
        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
        this.upiRewardCampaignConfig = upiRewardCampaignConfig;
        this.referAndRewardMessage = referAndRewardMessage;
        messages = referAndRewardMessage.get(Constants.StringConstants.REWARD_MESSAGE).getRewardMessage();
    }

    public RewardEventResponse getUpiReward(ReferAndReward referAndReward, String transactionType, Double transactionAmount) {

        List<RewardTransactionDetail> transactionDetailList = referAndReward.getTransactionDetailList();
        Optional<RewardMilestone> reward = evaluateReward(transactionDetailList);

        if (reward.isPresent()) {

            String rewardId = reward.get().getId();

            RewardEventResponse response = buildRewardResponse(rewardId);

            return response;
        }

        return null;
    }

    private RewardEventResponse buildRewardResponse(String rewardId) {

        RewardEventResponse response = new RewardEventResponse();

        RewardMessage rewardMessage = messages.get(rewardId);

        if (rewardMessage == null) {

            response.setRewardEligible(false);
            return response;
        }

        response.setRewardEligible(true);
        response.setTitle(rewardMessage.getUnrevealedTitle());
        response.setMessage(rewardMessage.getUnrevealedMessage());

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "\"Reward triggered for rewardId: {}", rewardId);

        return response;
    }


    public Optional<RewardMilestone> evaluateReward(List<RewardTransactionDetail> transactions) {

        if (transactions == null || transactions.isEmpty()) {
            return Optional.empty();
        }

        List<RewardMilestone> milestones = upiRewardCampaignConfig.getRewardMilestones();

        for (RewardMilestone milestone : milestones) {

            if (isMilestoneSatisfied(milestone, transactions)) {
                return Optional.of(milestone);
            }
        }

        return Optional.empty();
    }

    private boolean isMilestoneSatisfied(RewardMilestone milestone, List<RewardTransactionDetail> transactions) {

        switch (milestone.getScope()) {

            case "ONETIME":
                return checkOneTimeRule(milestone, transactions);

            case "DAILY":
                return checkDailyRule(milestone, transactions);

            case "MONTHLY":
                return checkMonthlyRule(milestone, transactions);

            case "WEEKLY":
                return checkWeeklyRule(milestone, transactions);

            default:
                return false;
        }
    }

    private boolean checkOneTimeRule(RewardMilestone milestone, List<RewardTransactionDetail> transactions) {

        if (milestone.getTransactionNumber() == null) {
            return false;
        }

        return transactions.size() == milestone.getTransactionNumber();
    }

    private boolean checkMonthlyRule(RewardMilestone milestone, List<RewardTransactionDetail> transactions) {

        LocalDate now = LocalDate.now();

        List<RewardTransactionDetail> monthlyTxns = transactions.stream().filter(txn -> convertUtils.toLocalDate(txn.getCreatedOn()).getMonth() == now.getMonth()).collect(Collectors.toList());

        if (milestone.getTransactionNumber() != null) {
            return monthlyTxns.size() == milestone.getTransactionNumber();
        }

        if (milestone.getP2PCount() != null) {
            long p2pCount = monthlyTxns.stream().filter(txn -> "P2P".equalsIgnoreCase(txn.getTxnType())).count();

            return p2pCount >= milestone.getP2PCount();
        }

        if (milestone.getP2MCount() != null) {
            long p2mCount = monthlyTxns.stream().filter(txn -> "P2M".equalsIgnoreCase(txn.getTxnType())).count();

            return p2mCount >= milestone.getP2MCount();
        }

        return false;
    }

    private boolean checkDailyRule(RewardMilestone milestone, List<RewardTransactionDetail> transactions) {

        LocalDate today = LocalDate.now();

        List<RewardTransactionDetail> dailyTxns = transactions.stream().filter(txn -> convertUtils.toLocalDate(txn.getCreatedOn()).isEqual(today)).collect(Collectors.toList());

        if (milestone.getP2PCount() != null) {

            long p2pCount = dailyTxns.stream().filter(txn -> "P2P".equalsIgnoreCase(txn.getTxnType())).count();

            return p2pCount >= milestone.getP2PCount();
        }

        if (milestone.getP2MCount() != null) {

            long p2mCount = dailyTxns.stream().filter(txn -> "P2M".equalsIgnoreCase(txn.getTxnType())).count();

            return p2mCount >= milestone.getP2MCount();
        }

        return false;
    }

    private boolean checkWeeklyRule(RewardMilestone milestone, List<RewardTransactionDetail> transactions) {

        if (milestone.getDays() == null) {
            return false;
        }

        Set<String> daysCompleted = transactions.stream().map(txn -> convertUtils.toLocalDate(txn.getCreatedOn()).getDayOfWeek().name()).collect(Collectors.toSet());

        return daysCompleted.containsAll(milestone.getDays());
    }

    private String getRewardMessage(String messageId) {
        Map<String, RewardMessageDetailDTO> rewardMessages = (Map<String, RewardMessageDetailDTO>) referAndRewardMessage.get(Constants.StringConstants.REWARD_MESSAGE);
        RewardMessageDetailDTO message = rewardMessages.get(messageId);
        return message.getUnrevealedMessage();
    }

}
