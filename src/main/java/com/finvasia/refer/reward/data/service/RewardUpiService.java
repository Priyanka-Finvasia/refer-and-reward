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

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RewardUpiService {

    private final DateTimeUtils dateTimeUtils;
    private final LoggerUtils loggerUtils;
    private final UpiRewardCampaignConfig upiRewardCampaignConfig;
    private final RewardMessageConfig referAndRewardMessage;
    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;
    private final List<String> oneTimeRewardIds = List.of("FIRST_UPI_TXN", "SECOND_UPI_TXN", "THIRD_UPI_TXN", "SEVENTH_ONETIME_TXN");
    private final List<String> pointStatus = List.of("ACTIVE", "PROVISIONAL");
    private final Map<String, RewardMilestone> milestoneMap;

    public RewardUpiService(LoggerUtils loggerUtils, DateTimeUtils dateTimeUtils, UpiRewardCampaignConfig upiRewardCampaignConfig, RewardMessageConfig referAndRewardMessage, RewardTransactionDetailRepository rewardTransactionDetailRepository) {
        this.loggerUtils = loggerUtils;
        this.dateTimeUtils = dateTimeUtils;
        this.upiRewardCampaignConfig = upiRewardCampaignConfig;
        this.referAndRewardMessage = referAndRewardMessage;
        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
        this.milestoneMap = upiRewardCampaignConfig.getRewardMilestones().stream().collect(Collectors.toMap(RewardMilestone::getId, m -> m));
    }

    public RewardEventResponse getUpiReward(ReferAndReward referAndReward) {

        if (referAndReward == null) {
            loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "Invalid request");
            return null;
        }

        String mobileNumber = referAndReward.getMobileNumber();
        String eventType = referAndReward.getEventType();

        // ✅ 1. ONETIME rewards (DB check - ACTIVE only)
        Set<String> givenOneTimeRewardSet = rewardTransactionDetailRepository.findGivenOnetimeRewards(mobileNumber, eventType, oneTimeRewardIds, pointStatus).stream().map(RewardTransactionDetail::getRewardMessageId).collect(Collectors.toSet());

        // ✅ 2. ALL current month transactions (single source)
        List<RewardTransactionDetail> transactions = rewardTransactionDetailRepository.findCurrentMonthTransactions(mobileNumber, eventType);

        if (CollectionUtils.isEmpty(transactions)) {
            loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "No transactions found for current month");
            return null;
        }

        // ✅ 3. MONTHLY rewards (derived from transactions)
        Set<String> givenMonthlyRewardSet = transactions.stream().map(RewardTransactionDetail::getRewardMessageId).filter(Objects::nonNull).collect(Collectors.toSet());

        // ✅ 4. Evaluate
        List<RewardMilestone> satisfiedMilestones = evaluateReward(transactions, givenOneTimeRewardSet, givenMonthlyRewardSet);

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


    public List<RewardMilestone> evaluateReward(List<RewardTransactionDetail> transactions, Set<String> givenOneTimeRewardSet, Set<String> givenMonthlyRewardSet) {

        transactions.sort(Comparator.comparing(RewardTransactionDetail::getCreatedOn));

        int currentTxnCount = transactions.size();

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "Evaluating reward for txnCount={}", currentTxnCount);

        List<RewardMilestone> milestones = upiRewardCampaignConfig.getRewardMilestones();

        List<RewardMilestone> result = new ArrayList<>();

        for (RewardMilestone milestone : milestones) {

            if (isMilestoneSatisfied(milestone, transactions, currentTxnCount, givenOneTimeRewardSet, givenMonthlyRewardSet)) {

                loggerUtils.printLogStatement(LogLevelEnum.INFO, "Milestone satisfied: {}", milestone.getId());

                result.add(milestone);
            }
        }

        return result;
    }

    private boolean isMilestoneSatisfied(RewardMilestone milestone, List<RewardTransactionDetail> transactions, int currentTxnCount, Set<String> givenOneTimeRewardSet, Set<String> givenMonthlyRewardSet) {

        return switch (milestone.getScope()) {

            case "ONETIME" -> checkOneTimeRule(milestone, currentTxnCount, givenOneTimeRewardSet);

            case "MONTHLY" -> checkMonthlyRule(milestone, transactions, givenMonthlyRewardSet);

            case "DAILY" -> checkDailyRule(milestone, transactions, givenMonthlyRewardSet);

            case "WEEKLY" -> checkWeeklyRule(milestone, transactions, givenMonthlyRewardSet);

            default -> false;
        };
    }

    private boolean checkOneTimeRule(RewardMilestone milestone, int currentTxnCount, Set<String> givenOneTimeRewardSet) {

        if (milestone.getTransactionNumber() == null) return false;

        if (givenOneTimeRewardSet.contains(milestone.getId())) return false;

        return currentTxnCount == milestone.getTransactionNumber();
    }

    private boolean checkMonthlyRule(RewardMilestone milestone, List<RewardTransactionDetail> transactions, Set<String> givenMonthlyRewardSet) {

        if (givenMonthlyRewardSet.contains(milestone.getId())) return false;

        List<RewardTransactionDetail> monthlyTxns = transactions.stream().filter(txn -> YearMonth.from(dateTimeUtils.toLocalDate(txn.getCreatedOn())).equals(YearMonth.now())).toList();

        int count = monthlyTxns.size();

        if (milestone.getTransactionNumber() != null) {
            return count == milestone.getTransactionNumber();
        }

        if (milestone.getP2pCount() != null) {
            long p2p = monthlyTxns.stream().filter(txn -> "P2P".equalsIgnoreCase(txn.getTransactionType())).count();
            return p2p == milestone.getP2pCount();
        }

        if (milestone.getP2mCount() != null) {
            long p2m = monthlyTxns.stream().filter(txn -> "P2M".equalsIgnoreCase(txn.getTransactionType())).count();
            return p2m == milestone.getP2mCount();
        }

        return false;
    }

    private boolean checkDailyRule(RewardMilestone milestone, List<RewardTransactionDetail> transactions, Set<String> givenDailyRewardSet) {

        if (givenDailyRewardSet.contains(milestone.getId())) return false;

        LocalDate today = LocalDate.now();

        List<RewardTransactionDetail> dailyTxns = transactions.stream().filter(txn -> dateTimeUtils.toLocalDate(txn.getCreatedOn()).equals(today)).toList();

        if (milestone.getP2pCount() != null) {
            long count = dailyTxns.stream().filter(txn -> "P2P".equalsIgnoreCase(txn.getTransactionType())).count();
            return count == milestone.getP2pCount();
        }

        if (milestone.getP2mCount() != null) {
            long count = dailyTxns.stream().filter(txn -> "P2M".equalsIgnoreCase(txn.getTransactionType())).count();
            return count == milestone.getP2mCount();
        }

        return false;
    }

    private boolean checkWeeklyRule(RewardMilestone milestone, List<RewardTransactionDetail> transactions, Set<String> givenWeeklyRewardSet) {

        if (givenWeeklyRewardSet.contains(milestone.getId())) return false;

        if (milestone.getDays() == null) return false;

        Set<String> completedDays = transactions.stream().map(txn -> dateTimeUtils.toLocalDate(txn.getCreatedOn())).filter(this::isCurrentWeek).map(date -> date.getDayOfWeek().name()).collect(Collectors.toSet());

        return completedDays.containsAll(milestone.getDays());
    }

    private RewardMessage getRewardMessage(String messageId) {
        return referAndRewardMessage.getRewardMessage().get(messageId);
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

    private boolean isCurrentWeek(LocalDate date) {

        WeekFields wf = WeekFields.ISO;

        LocalDate now = LocalDate.now();

        return date.get(wf.weekOfWeekBasedYear()) == now.get(wf.weekOfWeekBasedYear()) && date.getYear() == now.getYear();
    }
}
