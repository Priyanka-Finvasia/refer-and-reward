package com.finvasia.refer.reward.data.service;

import com.finvasia.common.dto.reward.RewardEventResponse;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.enums.TpapRewardEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.dto.RewardMessage;
import com.finvasia.refer.reward.data.dto.RewardMessageConfig;
import com.finvasia.refer.reward.data.dto.RewardMilestone;
import com.finvasia.refer.reward.data.dto.UpiRewardCampaignConfig;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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

    public RewardUpiService(LoggerUtils loggerUtils, DateTimeUtils dateTimeUtils, UpiRewardCampaignConfig upiRewardCampaignConfig, RewardMessageConfig referAndRewardMessage, RewardTransactionDetailRepository rewardTransactionDetailRepository) {
        this.loggerUtils = loggerUtils;
        this.dateTimeUtils = dateTimeUtils;
        this.upiRewardCampaignConfig = upiRewardCampaignConfig;
        this.referAndRewardMessage = referAndRewardMessage;
        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
    }

    public RewardEventResponse getUpiReward(RewardTransactionDetail rewardTransactionDetail, String mobileNumber, String eventType) {

        if (rewardTransactionDetail == null) {
            loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "Invalid request");
            return buildRewardResponse(null);
        }

        BigDecimal txnAmount;
        Integer minAmount = upiRewardCampaignConfig.getMinimumEligibleAmount();

        try {
            txnAmount = new BigDecimal(String.valueOf(rewardTransactionDetail.getTransactionAmount()));
        } catch (Exception e) {
            loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                    "Invalid transaction amount: " + rewardTransactionDetail.getTransactionAmount());
            return buildRewardResponse(null);
        }

        if (!isGlobalEligible(txnAmount, minAmount)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO,
                    "Transaction rejected - below minimum eligible amount: " + txnAmount);

            return buildRewardResponse(null);
        }

        Set<String> givenOneTimeRewardSet = rewardTransactionDetailRepository.findGivenOnetimeRewards(mobileNumber, eventType, oneTimeRewardIds, pointStatus, minAmount).stream().map(RewardTransactionDetail::getRewardMessageId).collect(Collectors.toSet());

        List<RewardTransactionDetail> transactions = rewardTransactionDetailRepository.findCurrentMonthTransactions(mobileNumber, eventType, minAmount);

        if (CollectionUtils.isEmpty(transactions)) {
            loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "No transactions found for current month");
            return buildRewardResponse(null);
        }

        Set<String> givenMonthlyRewardSet = transactions.stream().map(RewardTransactionDetail::getRewardMessageId).filter(Objects::nonNull).collect(Collectors.toSet());

        List<RewardMilestone> satisfiedMilestones = evaluateReward(transactions, givenOneTimeRewardSet, givenMonthlyRewardSet);

        if (!satisfiedMilestones.isEmpty()) {

            RewardMilestone selected = satisfiedMilestones.get(0);

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Selected milestone: {}", selected.getId());

            rewardTransactionDetailRepository.updateRewardMessageIdById(rewardTransactionDetail.getId(), selected.getId());

            return buildRewardResponse(selected.getId());
        }

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "No reward milestone satisfied");

        return buildRewardResponse(null);
    }

    private RewardEventResponse buildRewardResponse(String messageId) {

        RewardEventResponse response = new RewardEventResponse();

        RewardMessage rewardMessage = referAndRewardMessage.getRewardMessage().get(messageId);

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

        int currentTxnCount = transactions.size();

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "Evaluating reward for txnCount={}", currentTxnCount);

        List<RewardMilestone> milestones = upiRewardCampaignConfig.getRewardMilestones();

        List<RewardMilestone> result = new ArrayList<>();

        for (RewardMilestone milestone : milestones) {

            if (milestone.getActive() != null && milestone.getActive().equals(Boolean.TRUE) && isMilestoneSatisfied(milestone, transactions, currentTxnCount, givenOneTimeRewardSet, givenMonthlyRewardSet)) {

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

    private boolean checkMonthlyRule(RewardMilestone milestone, List<RewardTransactionDetail> monthlyTxns, Set<String> givenMonthlyRewardSet) {

        if (givenMonthlyRewardSet.contains(milestone.getId())) return false;

        int count = monthlyTxns.size();

        if (milestone.getTransactionNumber() != null && milestone.getMinAmount() != null && monthlyTxns.get(0).getTransactionAmount().compareTo(BigDecimal.valueOf(milestone.getMinAmount())) >= 0 ) {
            return count >= milestone.getTransactionNumber();
        }

        if (milestone.getP2pCount() != null && monthlyTxns.get(0).getTransactionType().equalsIgnoreCase(TpapRewardEnum.P2P.toString())) {
            long p2p = monthlyTxns.stream().filter(txn -> "P2P".equalsIgnoreCase(txn.getTransactionType()) && txn.getTransactionAmount().compareTo(BigDecimal.valueOf(milestone.getMinAmount())) >= 0).count();
            return p2p >= milestone.getP2pCount();
        }

        if (milestone.getP2mCount() != null && monthlyTxns.get(0).getTransactionType().equalsIgnoreCase(TpapRewardEnum.P2M.toString())) {
            long p2m = monthlyTxns.stream().filter(txn -> "P2M".equalsIgnoreCase(txn.getTransactionType())  && txn.getTransactionAmount().compareTo(BigDecimal.valueOf(milestone.getMinAmount())) >= 0).count();
            return p2m >= milestone.getP2mCount();
        }

        if (milestone.getP2mCount() != null && milestone.getP2mCount() != null) {
            long p2m = monthlyTxns.stream().filter(txn -> "P2M".equalsIgnoreCase(txn.getTransactionType())  && txn.getTransactionAmount().compareTo(BigDecimal.valueOf(milestone.getMinAmount())) >= 0).count();
            long p2p = monthlyTxns.stream().filter(txn -> "P2P".equalsIgnoreCase(txn.getTransactionType()) && txn.getTransactionAmount().compareTo(BigDecimal.valueOf(milestone.getMinAmount())) >= 0).count();

            return p2m >= milestone.getP2mCount() && p2p >= milestone.getP2pCount();

        }

        return false;
    }

    private boolean checkDailyRule(RewardMilestone milestone, List<RewardTransactionDetail> transactions, Set<String> givenDailyRewardSet) {

        if (givenDailyRewardSet.contains(milestone.getId())) return false;

        LocalDate today = LocalDate.now();

        List<RewardTransactionDetail> dailyTxns = transactions.stream().filter(txn -> dateTimeUtils.toLocalDate(txn.getCreatedOn()).equals(today)).toList();

        if (milestone.getP2pCount() != null && transactions.get(0).getTransactionType().equalsIgnoreCase(TpapRewardEnum.P2P.toString())) {
            long count = dailyTxns.stream().filter(txn -> "P2P".equalsIgnoreCase(txn.getTransactionType())).count();
            return count >= milestone.getP2pCount();
        }

        if (milestone.getP2mCount() != null && transactions.get(0).getTransactionType().equalsIgnoreCase(TpapRewardEnum.P2M.toString())) {
            long count = dailyTxns.stream().filter(txn -> "P2M".equalsIgnoreCase(txn.getTransactionType())).count();
            return count >= milestone.getP2mCount();
        }

        return false;
    }

//    private boolean checkWeeklyRule(RewardMilestone milestone, List<RewardTransactionDetail> transactions, Set<String> givenWeeklyRewardSet) {
//
//        if (givenWeeklyRewardSet.contains(milestone.getId())) return false;
//
//        if (milestone.getDays() == null) return false;
//
//        Set<String> completedDays = transactions.stream().map(txn -> dateTimeUtils.toLocalDate(txn.getCreatedOn())).filter(this::isCurrentWeek).map(date -> date.getDayOfWeek().name()).collect(Collectors.toSet());
//
//        return completedDays.containsAll(milestone.getDays());
//    }
    private boolean checkWeeklyRule(RewardMilestone milestone,
                                    List<RewardTransactionDetail> transactions,
                                    Set<String> givenWeeklyRewardSet) {


        if (givenWeeklyRewardSet.contains(milestone.getId())) {
            return false;
        }


        if (milestone.getDays() == null || milestone.getDays().isEmpty()) {
            return false;
        }

        String today = LocalDate.now().getDayOfWeek().name();

        if (!milestone.getDays().contains(today)) {
            return false;
        }


        List<RewardTransactionDetail> weeklyTxns = transactions.stream()
                .filter(txn -> isCurrentWeek(dateTimeUtils.toLocalDate(txn.getCreatedOn())))
                .collect(Collectors.toList());


        long p2pCount = weeklyTxns.stream()
                .filter(txn -> "P2P".equalsIgnoreCase(txn.getTransactionSubType()))
                .count();

        long p2mCount = weeklyTxns.stream()
                .filter(txn -> "P2M".equalsIgnoreCase(txn.getTransactionSubType()))
                .count();


        if (milestone.getP2pCount() != null && p2pCount >= milestone.getP2pCount()) {
            return false;
        }


        if (milestone.getP2mCount() != null && p2mCount >= milestone.getP2mCount()) {
            return false;
        }


        Set<String> completedDays = weeklyTxns.stream()
                .map(txn -> dateTimeUtils.toLocalDate(txn.getCreatedOn()).getDayOfWeek().name())
                .collect(Collectors.toSet());

        if (!completedDays.containsAll(milestone.getDays())) {
            return false;
        }

        return true;
    }

    private boolean isCurrentWeek(LocalDate date) {

        WeekFields wf = WeekFields.ISO;

        LocalDate now = LocalDate.now();

        return date.get(wf.weekOfWeekBasedYear()) == now.get(wf.weekOfWeekBasedYear()) && date.getYear() == now.getYear();
    }

    private boolean isGlobalEligible(BigDecimal txnAmount, Integer minAmount) {

        return minAmount == null ||
                txnAmount.compareTo(BigDecimal.valueOf(minAmount)) >= 0;
    }
}
