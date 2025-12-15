package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.AmazonS3Utils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.model.rr.RewardTransactionProjection;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardHistoryResponse;
import com.finvasia.refer.reward.data.dto.RewardTransactionHistory;
import com.finvasia.refer.reward.data.dto.TransactionHistoryDetail;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import jakarta.annotation.PostConstruct;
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

    private final AmazonS3Utils amazonS3Utils;
    private final PropertiesConfig propertiesConfig;
    private final Gson gson;

    private Map<String,String> rewardMessageMap;
    @PostConstruct
    public void init(){
        rewardMessageMap = initiateTransactionHistoryMessageFile();
    }

    private Map<String, String> initiateTransactionHistoryMessageFile() {
        String rewardString = amazonS3Utils.readFileAsStringFromS3(propertiesConfig.getS3BucketName(),
            propertiesConfig.getTransactionHisotryMessageFileUrl());

        return gson.fromJson(rewardString, new TypeToken<Map<String, Object>>() {
        }.getType());
    }

    public RewardTransactionHistory getRewardTransactionHistory(TransactionHistoryRequest transactionHistoryRequest) {

        String mobileNumber = userProfile.getMobileNumber();

        Pageable pageable = PageRequest.of(Integer.parseInt(transactionHistoryRequest.getPageNumber()), Integer.parseInt(transactionHistoryRequest.getPageSize()), Sort.by("id").descending());


        List<ReferAndReward> rewardsList = referAndRewardRepository.findByMobileNumber(mobileNumber);

        if (CollectionUtils.isEmpty(rewardsList)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward List Found by mobileNumber : {} ", mobileNumber);

            return new RewardTransactionHistory(0, Collections.emptyList(), Collections.emptyList());
        }
        long totalTransaction = rewardTransactionDetailRepository.countTotalReward(rewardsList);

        List<RewardTransactionProjection> transactionDetailList = rewardTransactionDetailRepository.findByRewardInAndIsUnlockRewardStatusTrueAndIsRedeemedTrue(rewardsList, pageable);

        if (CollectionUtils.isEmpty(transactionDetailList)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Transaction Found by mobileNumber : {} ", mobileNumber);

            return new RewardTransactionHistory(0, Collections.emptyList(), Collections.emptyList());
        }

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Transaction Details List size  : {} ", transactionDetailList.size());

        Map<Boolean, List<RewardHistoryResponse>> rewardHistoryResponseMap = mapRewardHistoryResponse(transactionDetailList);

        List<TransactionHistoryDetail> boostList = getRewardHistoryByMonth(rewardHistoryResponseMap.get(false));

        List<TransactionHistoryDetail> cashbackList = getRewardHistoryByMonth(rewardHistoryResponseMap.get(true));

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "TransactionHistory Details with  : boostList : {} : cashBackList : {} ", boostList.size(), cashbackList.size());
        return new RewardTransactionHistory(totalTransaction, boostList, cashbackList);
    }

    private Map<Boolean, List<RewardHistoryResponse>> mapRewardHistoryResponse(
            List<RewardTransactionProjection> transactionDetailList) {

        return transactionDetailList.stream().filter(transactionDetail -> Objects.nonNull(transactionDetail.getCurrencyValue())).
                map(transactionDetail -> {

                    RewardHistoryResponse rewardHistoryResponse = getRewardHistory(transactionDetail);

                    return new AbstractMap.SimpleEntry<>(StringConstants.CASH_BACK.equalsIgnoreCase(transactionDetail.getRewardType()), rewardHistoryResponse);

                }).collect(Collectors.partitioningBy(Map.Entry::getKey, Collectors.mapping(Map.Entry::getValue, Collectors.toList())));
    }


    private RewardHistoryResponse getRewardHistory(RewardTransactionProjection transactionDetail) {
        RewardHistoryResponse rewardHistoryResponse = new RewardHistoryResponse();

        String message = "";

       if(StringUtils.hasText(transactionDetail.getRewardMessageId())){
           message = rewardMessageMap.get(transactionDetail.getRewardMessageId()).toString().replace("[POINT]",transactionDetail.getCurrencyValue().toString());
       }
           message =  StringUtils.hasText(message) ? message :  rewardMessageMap.get("message").toString().replace("[POINT]",transactionDetail.getCurrencyValue().toString());


        boolean isExpired = dateTimeUtils.isExpiredRewards(new Date(), transactionDetail.getExpiryDate());

        rewardHistoryResponse.setRewardExpired(isExpired);
       rewardHistoryResponse.setDescription(message);

        rewardHistoryResponse.setType(StringConstants.BURN.equalsIgnoreCase(transactionDetail.getTransactionType()) ? "debit" : "credit");

        rewardHistoryResponse.setPoints(transactionDetail.getCurrencyValue().intValue());

        rewardHistoryResponse.setTransactionDate(transactionDetail.getCreatedOn());

        rewardHistoryResponse.setRewardId(transactionDetail.getId());

        return rewardHistoryResponse;
    }

    private List<TransactionHistoryDetail> getRewardHistoryByMonth(
            List<RewardHistoryResponse> transactionDetailList) {

        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern(StringConstants.MONTH_YEAR_FORMATE);

        Map<String, List<RewardHistoryResponse>> groupedMap =
                transactionDetailList.stream()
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

        return response;
    }
}
