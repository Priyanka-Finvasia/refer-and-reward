package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.enums.RewardTypeEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.model.rr.RewardTransactionProjection;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardHistoryResponse;
import com.finvasia.refer.reward.data.dto.RewardTransactionHistory;
import com.finvasia.refer.reward.data.dto.TransactionHistoryDetail;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import com.finvasia.refer.reward.data.dto.RewardMessage;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.AbstractMap;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import com.finvasia.refer.reward.data.util.MessageUtility;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class RewardTransactionHistoryService {

    private final LoggerUtils loggerUtils;

    private final UserProfile userProfile;

    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;

    private final ReferAndRewardRepository referAndRewardRepository;

    private final DateTimeUtils dateTimeUtils;

    private final MessageUtility messageUtility;

    public RewardTransactionHistory getRewardTransactionHistory(TransactionHistoryRequest transactionHistoryRequest) {

        String mobileNumber = userProfile.getMobileNumber();

        Pageable pageable = PageRequest.of(Integer.parseInt(transactionHistoryRequest.getPageNumber()), Integer.parseInt(transactionHistoryRequest.getPageSize()), Sort.by("id").descending());


        List<ReferAndReward> rewardsList = referAndRewardRepository.findByMobileNumber(mobileNumber);

        if (CollectionUtils.isEmpty(rewardsList)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward List Found by mobileNumber : {} ", mobileNumber);

            return new RewardTransactionHistory(0, Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
        }
        long totalTransaction = rewardTransactionDetailRepository.countTotalReward(rewardsList);

        List<RewardTransactionProjection> transactionDetailList = rewardTransactionDetailRepository.findByPointStatusActiveAndRewardIdIn(rewardsList, pageable);

        if (CollectionUtils.isEmpty(transactionDetailList)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Transaction Found by mobileNumber : {} ", mobileNumber);

            return new RewardTransactionHistory(totalTransaction, Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
        }

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Transaction Details List size  : {} ", transactionDetailList.size());

        Map<Boolean, List<RewardHistoryResponse>> rewardHistoryResponseMap = mapRewardHistoryResponse(transactionDetailList);

        List<TransactionHistoryDetail> boostList = getRewardHistoryByMonth(rewardHistoryResponseMap.get(false), RewardTypeEnum.POINT.name());

        List<TransactionHistoryDetail> cashbackList = getRewardHistoryByMonth(rewardHistoryResponseMap.get(true), RewardTypeEnum.CASHBACK.name());

        List<TransactionHistoryDetail> digiGoldList = getRewardHistoryByMonth(rewardHistoryResponseMap.get(false), RewardTypeEnum.DIGIGOLD.name());

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "TransactionHistory Details with  : boostList : {} : cashBackList : {} ", boostList.size(), cashbackList.size());
        return new RewardTransactionHistory(totalTransaction, boostList, cashbackList, digiGoldList);
    }

    private Map<Boolean, List<RewardHistoryResponse>> mapRewardHistoryResponse(
            List<RewardTransactionProjection> transactionDetailList) {

        return transactionDetailList.stream().filter(transactionDetail -> Objects.nonNull(transactionDetail.getDenomination())).
                map(transactionDetail -> {

                    RewardHistoryResponse rewardHistoryResponse = getRewardHistory(transactionDetail);

                    return new AbstractMap.SimpleEntry<>(StringConstants.CASH_BACK.equalsIgnoreCase(transactionDetail.getRewardType()), rewardHistoryResponse);

                }).collect(Collectors.partitioningBy(Map.Entry::getKey, Collectors.mapping(Map.Entry::getValue, Collectors.toList())));
    }


    private RewardHistoryResponse getRewardHistory(RewardTransactionProjection transactionDetail) {
        RewardHistoryResponse rewardHistoryResponse = new RewardHistoryResponse();

        RewardMessage rewardMessage = messageUtility.getEligibilityMessage(transactionDetail.getRewardMessageId(), transactionDetail.getRewardType());

        String message =  StringUtils.hasText(rewardMessage.getMessage())
                ? rewardMessage.getMessage() : messageUtility.defaultMessage(transactionDetail.getRewardType());

        String responseMessage = messageUtility.getEligibleMessage(transactionDetail.getDenomination(), message);


        boolean isExpired = dateTimeUtils.isExpiredRewards(new Date(), transactionDetail.getExpiryDate());
        rewardHistoryResponse.setRewardExpired(isExpired);
        rewardHistoryResponse.setDescription(responseMessage);

        rewardHistoryResponse.setType(StringConstants.BURN.equalsIgnoreCase(transactionDetail.getTransactionType()) ? "debit" : "credit");

        rewardHistoryResponse.setPoints(transactionDetail.getDenomination().intValue());

        rewardHistoryResponse.setTransactionDate(transactionDetail.getCreatedOn());

        rewardHistoryResponse.setRewardId(transactionDetail.getId());

        rewardHistoryResponse.setRewardType(transactionDetail.getRewardType());

        rewardHistoryResponse.setGoldAmount(transactionDetail.getGoldAmount());

        return rewardHistoryResponse;
    }

    private List<TransactionHistoryDetail> getRewardHistoryByMonth(
            List<RewardHistoryResponse> transactionDetailList, String rewardType) {

        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern(StringConstants.MONTH_YEAR_FORMATE);

        Map<String, List<RewardHistoryResponse>> groupedMap =
                transactionDetailList.stream()
                        .filter(txn -> rewardType.equalsIgnoreCase(txn.getRewardType())
                        )
                        .collect(Collectors.groupingBy(
                                transaction -> {
                                    LocalDateTime dateTime = LocalDateTime.parse(transaction.getTransactionDate(),
                                            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss[.S]")
                                    );
                                    return monthFormatter.format(dateTime);
                                },
                                Collectors.mapping(
                                        this::mapTransactionHistoryResponse,
                                        Collectors.toList()
                                )
                        ));
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "getRewardHistoryByMonth Details : {} ", groupedMap);

        return groupedMap.entrySet().stream()
                .sorted(Comparator.comparing(
                        entry -> YearMonth.parse(entry.getKey(), monthFormatter),
                        Comparator.reverseOrder()
                ))
                .map(entry -> new TransactionHistoryDetail(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
    }

    private RewardHistoryResponse mapTransactionHistoryResponse(RewardHistoryResponse transaction) {

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "mapRewardHistoryResponse Details :");

        RewardHistoryResponse response = new RewardHistoryResponse();
        response.setDescription(transaction.getDescription());
        response.setType(StringConstants.BURN.equalsIgnoreCase(transaction.getType())
                ? "debit" : "credit");
        response.setPoints(transaction.getPoints());
        response.setTransactionDate(transaction.getTransactionDate());
        response.setRewardId(transaction.getRewardId());
        response.setRewardExpired(transaction.isRewardExpired());
        response.setGoldAmount(transaction.getGoldAmount());

        return response;
    }
}
