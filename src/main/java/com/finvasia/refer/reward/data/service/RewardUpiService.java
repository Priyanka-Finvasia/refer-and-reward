package com.finvasia.refer.reward.data.service;

import com.finvasia.common.dto.reward.RewardEventResponse;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.RewardMessage;
import com.finvasia.refer.reward.data.dto.RewardMessageConfig;
import com.finvasia.refer.reward.data.dto.RewardMilestone;
import com.finvasia.refer.reward.data.dto.UpiRewardCampaignConfig;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RewardUpiService {

    private final DateTimeUtils dateTimeUtils;
    private final LoggerUtils loggerUtils;
    private final UpiRewardCampaignConfig upiRewardCampaignConfig;
    private final Map<String, RewardMessageConfig> referAndRewardMessage;
    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;
    Map<String, RewardMessage> messages;

    public RewardUpiService(LoggerUtils loggerUtils, DateTimeUtils dateTimeUtils, UpiRewardCampaignConfig upiRewardCampaignConfig, Map<String, RewardMessageConfig> referAndRewardMessage, RewardTransactionDetailRepository rewardTransactionDetailRepository) {
        this.loggerUtils = loggerUtils;
        this.dateTimeUtils = dateTimeUtils;
        this.upiRewardCampaignConfig = upiRewardCampaignConfig;
        this.referAndRewardMessage = referAndRewardMessage;
        messages = referAndRewardMessage.get(Constants.StringConstants.REWARD_MESSAGE).getRewardMessage();
        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
    }

    public RewardEventResponse getUpiReward(ReferAndReward referAndReward) {

        if (referAndReward == null || CollectionUtils.isEmpty(referAndReward.getTransactionDetailList())) {
            loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "No transaction details found for reward evaluation");
            return null;
        }

        String mobileNumber = referAndReward.getMobileNumber();

        List<RewardTransactionDetail> transactions = referAndReward.getTransactionDetailList();

        Map<String, Set<String>> rewardedMap = getRewardedMilestonesByScope(transactions);

        List<RewardMilestone> satisfiedMilestones = evaluateReward(transactions, rewardedMap);

        if (!satisfiedMilestones.isEmpty()) {

            RewardMilestone selected = satisfiedMilestones.get(0);

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Selected milestone: {}", selected.getId());

            updateMessageId(selected.getId(), referAndReward);

            return buildRewardResponse(selected.getId());
        }

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "No reward milestone satisfied");

        return null;
    }

    private RewardEventResponse buildRewardResponse(String messageId) {

        RewardEventResponse response = new RewardEventResponse();

        RewardMessage rewardMessage = getRewardMessage(messageId);

        if (rewardMessage == null) {

            response.setRewardEligible(false);
            return response;
        }

        response.setRewardEligible(true);
        response.setTitle(rewardMessage.getUnrevealedTitle());
        response.setMessage(rewardMessage.getUnrevealedMessage());

        return response;
    }


    public List<RewardMilestone> evaluateReward(List<RewardTransactionDetail> transactions, Map<String, Set<String>> rewardedMap) {

        transactions.sort(Comparator.comparing(RewardTransactionDetail::getCreatedOn));

        int currentTxnCount = transactions.size();

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "Evaluating reward for txnCount={}", currentTxnCount);

        List<RewardMilestone> milestones = upiRewardCampaignConfig.getRewardMilestones();

        List<RewardMilestone> result = new ArrayList<>();

        for (RewardMilestone milestone : milestones) {

            if (isMilestoneSatisfied(milestone, transactions, rewardedMap, currentTxnCount)) {

                loggerUtils.printLogStatement(LogLevelEnum.INFO, "Milestone satisfied: {}", milestone.getId());

                result.add(milestone);
            }
        }

        return result;
    }

    private boolean isMilestoneSatisfied(RewardMilestone milestone, List<RewardTransactionDetail> transactions, Map<String, Set<String>> rewardedMap, int currentTxnCount) {

        return switch (milestone.getScope()) {

            case "ONETIME" -> checkOneTimeRule(milestone, currentTxnCount, rewardedMap);

            case "MONTHLY" -> checkMonthlyRule(milestone, transactions, rewardedMap);

            case "DAILY" -> checkDailyRule(milestone, transactions, rewardedMap);

            case "WEEKLY" -> checkWeeklyRule(milestone, transactions, rewardedMap);

            default -> false;
        };
    }

    private boolean checkOneTimeRule(RewardMilestone milestone, int currentTxnCount, Map<String, Set<String>> rewardedMap) {

        if (milestone.getTransactionNumber() == null) return false;

        if (rewardedMap.getOrDefault("ONETIME", Set.of()).contains(milestone.getId())) return false;

        return currentTxnCount == milestone.getTransactionNumber();
    }

    private boolean checkMonthlyRule(RewardMilestone milestone, List<RewardTransactionDetail> transactions, Map<String, Set<String>> rewardedMap) {

        if (rewardedMap.getOrDefault("MONTHLY", Set.of()).contains(milestone.getId())) return false;

        List<RewardTransactionDetail> monthlyTxns = transactions.stream().filter(txn -> YearMonth.from(dateTimeUtils.toLocalDate(txn.getCreatedOn())).equals(YearMonth.now())).toList();

        int count = monthlyTxns.size();

        if (milestone.getTransactionNumber() != null) {
            return count == milestone.getTransactionNumber();
        }

        if (milestone.getP2PCount() != null) {
            long p2p = monthlyTxns.stream().filter(txn -> "P2P".equalsIgnoreCase(txn.getTransactionType())).count();
            return p2p == milestone.getP2PCount();
        }

        if (milestone.getP2MCount() != null) {
            long p2m = monthlyTxns.stream().filter(txn -> "P2M".equalsIgnoreCase(txn.getTransactionType())).count();
            return p2m == milestone.getP2MCount();
        }

        return false;
    }

    private boolean checkDailyRule(RewardMilestone milestone, List<RewardTransactionDetail> transactions, Map<String, Set<String>> rewardedMap) {

        if (rewardedMap.getOrDefault("DAILY", Set.of()).contains(milestone.getId())) return false;

        LocalDate today = LocalDate.now();

        List<RewardTransactionDetail> dailyTxns = transactions.stream().filter(txn -> dateTimeUtils.toLocalDate(txn.getCreatedOn()).equals(today)).toList();

        if (milestone.getP2PCount() != null) {
            long count = dailyTxns.stream().filter(txn -> "P2P".equalsIgnoreCase(txn.getTransactionType())).count();
            return count == milestone.getP2PCount();
        }

        if (milestone.getP2MCount() != null) {
            long count = dailyTxns.stream().filter(txn -> "P2M".equalsIgnoreCase(txn.getTransactionType())).count();
            return count == milestone.getP2MCount();
        }

        return false;
    }

    private boolean checkWeeklyRule(RewardMilestone milestone, List<RewardTransactionDetail> transactions, Map<String, Set<String>> rewardedMap) {

        if (rewardedMap.getOrDefault("WEEKLY", Set.of()).contains(milestone.getId())) return false;

        if (milestone.getDays() == null) return false;

        Set<String> completedDays = transactions.stream().map(txn -> dateTimeUtils.toLocalDate(txn.getCreatedOn())).filter(this::isCurrentWeek).map(date -> date.getDayOfWeek().name()).collect(Collectors.toSet());

        return completedDays.containsAll(milestone.getDays());
    }

    private RewardMessage getRewardMessage(String messageId) {
        Map<String, RewardMessage> rewardMessages = (Map<String, RewardMessage>) referAndRewardMessage.get(Constants.StringConstants.REWARD_MESSAGE);
        return rewardMessages.get(messageId);
    }

    private void updateMessageId(String messageId, ReferAndReward referAndReward) {

        List<RewardTransactionDetail> transactionDetails = referAndReward.getTransactionDetailList();

        if (CollectionUtils.isEmpty(transactionDetails)) {
            return;
        }

        List<RewardTransactionDetail> eligibleTransactions = transactionDetails.stream().filter(detail -> (Constants.StringConstants.PROVISIONAL_POINT_STATUS.equalsIgnoreCase(detail.getPointStatus()) || Constants.StringConstants.ACTIVE_POINT_STATUS.equalsIgnoreCase(detail.getPointStatus())) && !StringUtils.hasText(detail.getRewardMessageId())).toList();

        if (CollectionUtils.isEmpty(eligibleTransactions)) {
            return;
        }

        eligibleTransactions.forEach(detail -> detail.setRewardMessageId(messageId));

        rewardTransactionDetailRepository.saveAll(eligibleTransactions);
    }

    private Set<String> getAlreadyRewardedMilestones(List<RewardTransactionDetail> allTransactions) {

        return allTransactions.stream().map(RewardTransactionDetail::getRewardMessageId).filter(StringUtils::hasText).collect(Collectors.toSet());
    }


    private Map<String, Set<String>> getRewardedMilestonesByScope(List<RewardTransactionDetail> allTransactions) {

        Map<String, Set<String>> rewardMap = new HashMap<>();

        for (RewardTransactionDetail txn : allTransactions) {

            if (!StringUtils.hasText(txn.getRewardMessageId())) continue;

            String milestoneId = txn.getRewardMessageId();

            RewardMilestone milestone = upiRewardCampaignConfig.getMilestoneById(milestoneId);

            if (milestone == null) continue;

            String scope = milestone.getScope();

            LocalDate txnDate = dateTimeUtils.toLocalDate(txn.getCreatedOn());

            if ("DAILY".equals(scope) && !txnDate.equals(LocalDate.now())) continue;

            if ("MONTHLY".equals(scope) && !YearMonth.from(txnDate).equals(YearMonth.now())) continue;

            if ("WEEKLY".equals(scope) && !isCurrentWeek(txnDate)) continue;

            rewardMap.computeIfAbsent(scope, k -> new HashSet<>()).add(milestoneId);
        }

        return rewardMap;
    }

    private boolean isCurrentWeek(LocalDate date) {

        WeekFields wf = WeekFields.ISO;

        LocalDate now = LocalDate.now();

        return date.get(wf.weekOfWeekBasedYear()) == now.get(wf.weekOfWeekBasedYear()) && date.getYear() == now.getYear();
    }
}
