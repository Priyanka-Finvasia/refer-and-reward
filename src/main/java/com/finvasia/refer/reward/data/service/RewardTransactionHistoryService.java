package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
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
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import java.util.AbstractMap;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
public class RewardTransactionHistoryService {


    private final LoggerUtils loggerUtils;
    private final UserProfile userProfile;
    private  final RewardTransactionDetailRepository rewardTransactionDetailRepository;
    private final ReferAndRewardRepository referAndRewardRepository;
    public RewardTransactionHistoryService(LoggerUtils loggerUtils,UserProfile userProfile, RewardTransactionDetailRepository rewardTransactionDetailRepository,
        ReferAndRewardRepository referAndRewardRepository) {
        this.loggerUtils = loggerUtils;
        this.userProfile = userProfile;
        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
        this.referAndRewardRepository = referAndRewardRepository;
    }

    public RewardTransactionHistory getRewardTransactionHistory(TransactionHistoryRequest transactionHistoryRequest) {

        validateDateField(transactionHistoryRequest.getStartDate(), "Start Date");
        validateDateField(transactionHistoryRequest.getEndDate(), "End Date");
        validateNumericField(transactionHistoryRequest.getPageSize(), "Page Size");
        validateNumericField(transactionHistoryRequest.getPageNumber(), "Page Number");

        String mobileNumber = userProfile.getMobileNumber();

        Pageable pageable = PageRequest.of(Integer.parseInt(transactionHistoryRequest.getPageNumber()), Integer.parseInt(transactionHistoryRequest.getPageSize()), Sort.by("id").descending());


        List<ReferAndReward> rewardsList = referAndRewardRepository.findByMobileNumber(mobileNumber);
        if (CollectionUtils.isEmpty(rewardsList)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward List Found by mobileNumber : {} ",mobileNumber);

            return new RewardTransactionHistory(Collections.emptyList(), Collections.emptyList());
        }
        List<RewardTransactionProjection> transactionDetailList = getTransactionListByPaginationOrDateRange(transactionHistoryRequest,rewardsList,pageable);

        if(CollectionUtils.isEmpty(transactionDetailList)){

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Reward Transaction Found by mobileNumber : {} ",mobileNumber);

            return new RewardTransactionHistory(Collections.emptyList(), Collections.emptyList());
        }

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Transaction Details List size  : {} ",transactionDetailList);

        Map<Boolean,List<RewardHistoryResponse>> rewardHistoryResponseMap = getRewardHistoryResponse(transactionDetailList);

        List<RewardHistoryResponse> cashBackList = rewardHistoryResponseMap.getOrDefault(true, Collections.emptyList());

        List<RewardHistoryResponse> boostList = rewardHistoryResponseMap.getOrDefault(false, Collections.emptyList());

        return new RewardTransactionHistory(boostList, cashBackList);
    }

    private Map<Boolean, List<RewardHistoryResponse>> getRewardHistoryResponse(List<RewardTransactionProjection> transactionDetailList) {
        return transactionDetailList.stream().filter(transactionDetail -> Objects.nonNull(transactionDetail.getCurrencyValue())).
            map(transactionDetail ->{

                RewardHistoryResponse rewardHistoryResponse = getRewardHistory(transactionDetail);

                return new AbstractMap.SimpleEntry<>(StringConstants.CASH_BACK.equalsIgnoreCase(transactionDetail.getRewardType()),rewardHistoryResponse);

            }).collect(Collectors.partitioningBy(Map.Entry::getKey,Collectors.mapping(Map.Entry::getValue, Collectors.toList())));
    }

    private List<RewardTransactionProjection> getTransactionListByPaginationOrDateRange( TransactionHistoryRequest transactionHistoryRequest,
        List<ReferAndReward> rewardsList, Pageable pageable) {

        if(StringUtils.hasText(transactionHistoryRequest.getStartDate()) && StringUtils.hasText(transactionHistoryRequest.getEndDate())){

            Date startDate = DateTimeUtils.toStartOfDay(transactionHistoryRequest.getStartDate());
            Date endDate = DateTimeUtils.toEndOfDay(transactionHistoryRequest.getEndDate());

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "star_date : {} | end_date : {} ", startDate,endDate);

           return   rewardTransactionDetailRepository.findByRewardInAndIsUnlockRewardStatusTrueAndIsRedeemedTrueAndCreatedOnGreaterThanEqualAndCreatedOnLessThanEqual(rewardsList,startDate,endDate,pageable);

        }
            return rewardTransactionDetailRepository.findByRewardInAndIsUnlockRewardStatusTrueAndIsRedeemedTrue(rewardsList,pageable);

    }

    private RewardHistoryResponse getRewardHistory(RewardTransactionProjection transactionDetail) {
        RewardHistoryResponse rewardHistoryResponse = new RewardHistoryResponse();

        rewardHistoryResponse.setDescription(" Redemption of amount Rs. "+transactionDetail.getCurrencyValue()+" at Jumpp Mobile App");

        rewardHistoryResponse.setType(StringConstants.BURN.equalsIgnoreCase(transactionDetail.getTransactionType()) ? "debit" :"credit");

        rewardHistoryResponse.setPoints(transactionDetail.getCurrencyValue().intValue());

        rewardHistoryResponse.setTransactionDate(transactionDetail.getCreatedOn().toString());

        rewardHistoryResponse.setRewardId(transactionDetail.getId());
        return rewardHistoryResponse;
    }

    private void validateDateField(String date, String label) {
        if (StringUtils.hasText(date)) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "{} : | {}", label, date);
            DateTimeUtils.isDateValid(date);
        }
    }

    private void validateNumericField(String value, String label) {
        if (StringUtils.hasText(value)) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "{} : | {}", label, value);
            if (!value.matches(Constants.RegexpPattern.PAGE_PATTERN)) {
                throw new ValidationException("Invalid " + label.toLowerCase() + ": should be numeric");
            }
            return;
        }
        throw new ValidationException("Invalid " + label.toLowerCase() + ": should be numeric");
    }
}
