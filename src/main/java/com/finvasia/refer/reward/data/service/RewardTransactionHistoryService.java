package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.model.rr.RewardTransactionProjection;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardHistoryResponse;
import com.finvasia.refer.reward.data.dto.RewardTransactionHistory;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import com.finvasia.refer.reward.data.model.UserProfile;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.AbstractMap;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class RewardTransactionHistoryService {


    private final LoggerUtils loggerUtils;
    private final UserProfile userProfile;
    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;
    private final ReferAndRewardRepository referAndRewardRepository;

    public RewardTransactionHistoryService(LoggerUtils loggerUtils, UserProfile userProfile,
            RewardTransactionDetailRepository rewardTransactionDetailRepository,
            ReferAndRewardRepository referAndRewardRepository) {
        this.loggerUtils = loggerUtils;
        this.userProfile = userProfile;
        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
        this.referAndRewardRepository = referAndRewardRepository;
    }

    public RewardTransactionHistory getRewardTransactionHistory(TransactionHistoryRequest transactionHistoryRequest) {

        String mobileNumber = userProfile.getMobileNumber();

        Pageable pageable = PageRequest.of(Integer.parseInt(transactionHistoryRequest.getPageNumber()), Integer.parseInt(transactionHistoryRequest.getPageSize()), Sort.by("id").descending());


        List<ReferAndReward> rewardsList = referAndRewardRepository.findByMobileNumber(mobileNumber);

        if (CollectionUtils.isEmpty(rewardsList)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward List Found by mobileNumber : {} ", mobileNumber);

            return new RewardTransactionHistory(0, Collections.emptyMap(), Collections.emptyMap());
        }
        long totalTransaction = rewardTransactionDetailRepository.countByRewardInAndIsUnlockRewardStatusTrueAndIsRedeemedTrue(rewardsList);

        List<RewardTransactionProjection> transactionDetailList = rewardTransactionDetailRepository.findByRewardInAndIsUnlockRewardStatusTrueAndIsRedeemedTrue(rewardsList, pageable);

        if (CollectionUtils.isEmpty(transactionDetailList)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Transaction Found by mobileNumber : {} ", mobileNumber);

            return new RewardTransactionHistory(0, Collections.emptyMap(), Collections.emptyMap());
        }

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Transaction Details List size  : {} ", transactionDetailList.size());

        Map<Boolean, List<RewardHistoryResponse>> rewardHistoryResponseMap = getRewardHistoryResponse(transactionDetailList);

        Map<String, List<RewardHistoryResponse>> cashBackList = getRewardHistoryByMonth(rewardHistoryResponseMap.get(true));

        Map<String, List<RewardHistoryResponse>> boostList = getRewardHistoryByMonth(rewardHistoryResponseMap.get(false));

        return new RewardTransactionHistory(totalTransaction, boostList, cashBackList);
    }

    private Map<Boolean, List<RewardHistoryResponse>> getRewardHistoryResponse(
            List<RewardTransactionProjection> transactionDetailList) {
        return transactionDetailList.stream().filter(transactionDetail -> Objects.nonNull(transactionDetail.getCurrencyValue())).
                map(transactionDetail -> {

                    RewardHistoryResponse rewardHistoryResponse = getRewardHistory(transactionDetail);

                    return new AbstractMap.SimpleEntry<>(StringConstants.CASH_BACK.equalsIgnoreCase(transactionDetail.getRewardType()), rewardHistoryResponse);

                }).collect(Collectors.partitioningBy(Map.Entry::getKey, Collectors.mapping(Map.Entry::getValue, Collectors.toList())));
    }


    private RewardHistoryResponse getRewardHistory(RewardTransactionProjection transactionDetail) {
        RewardHistoryResponse rewardHistoryResponse = new RewardHistoryResponse();

        rewardHistoryResponse.setDescription(" Redemption of amount Rs. " + transactionDetail.getCurrencyValue() + " at Jumpp Mobile App");

        rewardHistoryResponse.setType(StringConstants.BURN.equalsIgnoreCase(transactionDetail.getTransactionType()) ? "debit" : "credit");

        rewardHistoryResponse.setPoints(transactionDetail.getCurrencyValue().intValue());

        rewardHistoryResponse.setTransactionDate(transactionDetail.getCreatedOn());

        rewardHistoryResponse.setRewardId(transactionDetail.getId());

        return rewardHistoryResponse;
    }

    private Map<String, List<RewardHistoryResponse>> getRewardHistoryByMonth(
            List<RewardHistoryResponse> transactionDetailList) {

        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern(StringConstants.MONTH_YEAR_FORMATE);

        return transactionDetailList.stream()
                .filter(transaction -> Objects.nonNull(transaction.getPoints()))
                .collect(Collectors.groupingBy(
                        transaction -> {
                            LocalDateTime dateTime = LocalDateTime.parse(
                                    transaction.getTransactionDate(),
                                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss[.S]")
                            );
                            return monthFormatter.format(dateTime);
                        },
                        Collectors.mapping(this::getRewardHistoryResponse, Collectors.toList())
                )).entrySet().stream().sorted(Comparator.comparing(entry -> YearMonth.parse(entry.getKey(), monthFormatter),
                        Comparator.reverseOrder())).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (key, value) -> value, LinkedHashMap::new));
    }

    private RewardHistoryResponse getRewardHistoryResponse(RewardHistoryResponse transaction) {
        RewardHistoryResponse response = new RewardHistoryResponse();
        response.setDescription(String.format("Redemption of amount Rs. %s at Jumpp Mobile App",
                transaction.getPoints()));
        response.setType(Constants.StringConstants.BURN.equalsIgnoreCase(transaction.getType())
                ? "debit" : "credit");
        response.setPoints(transaction.getPoints());
        response.setTransactionDate(transaction.getTransactionDate());
        response.setRewardId(transaction.getRewardId());
        return response;
    }
}
