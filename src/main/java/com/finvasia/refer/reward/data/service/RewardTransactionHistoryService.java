package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.nbdb.model.rr.RewardTransactionProjection;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardHistoryResponse;
import com.finvasia.refer.reward.data.dto.RewardTransactionHistory;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import com.finvasia.refer.reward.data.util.EncryptDecryptUtil;
import java.util.AbstractMap;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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


        Set<Long> rewardsList = referAndRewardRepository.findIdsByMobileNumber(mobileNumber);
        if (CollectionUtils.isEmpty(rewardsList)) {
            return new RewardTransactionHistory(Collections.emptyList(), Collections.emptyList());
        }
        List<RewardTransactionProjection> transactionDetailList;

        if(Objects.nonNull(transactionHistoryRequest) && !StringUtils.hasText(transactionHistoryRequest.getPageNumber()) && !StringUtils.hasText(transactionHistoryRequest.getPageSize())){

            transactionDetailList = rewardTransactionDetailRepository.findByRewardIdInAndIsUnlockRewardStatusTrueAndIsRedeemedTrue(rewardsList,pageable);

        }else{


            if(StringUtils.hasText(transactionHistoryRequest.getStartDate()) && StringUtils.hasText(transactionHistoryRequest.getEndDate())){
                Date startDate = null;
                Date endDate = null;

                if(StringUtils.hasText(transactionHistoryRequest.getStartDate())){

                    startDate = DateTimeUtils.toStartOfDay(transactionHistoryRequest.getStartDate());

                }if(StringUtils.hasText(transactionHistoryRequest.getEndDate())){

                    endDate  = DateTimeUtils.toEndOfDay(transactionHistoryRequest.getEndDate());
                }

                loggerUtils.printLogStatement(LogLevelEnum.INFO, "star_date : {} | end_date : {} ", startDate,endDate);

                transactionDetailList = rewardTransactionDetailRepository.findByRewardIdInAndIsUnlockRewardStatusTrueAndIsRedeemedTrueAndCreatedOnGreaterThanEqualAndCreatedOnLessThanEqual(rewardsList,startDate,endDate,pageable);

            }else{
                transactionDetailList = rewardTransactionDetailRepository.findByRewardIdInAndIsUnlockRewardStatusTrueAndIsRedeemedTrue(rewardsList,pageable);

            }

        }

        Map<Boolean,List<RewardHistoryResponse>> statementResponseMap = transactionDetailList.stream().filter(transactionDetail -> Objects.nonNull(transactionDetail.getCurrencyValue())).
            map(transactionDetail ->{

            RewardHistoryResponse rewardHistoryResponse = getRewardHisotry(transactionDetail);

            return new AbstractMap.SimpleEntry<>(StringConstants.CASH_BACK.equalsIgnoreCase(transactionDetail.getRewardType()),rewardHistoryResponse);

        }).collect(Collectors.partitioningBy(Map.Entry::getKey,Collectors.mapping(Map.Entry::getValue, Collectors.toList())));

        List<RewardHistoryResponse> cashBackList = statementResponseMap.getOrDefault(true, Collections.emptyList());

        List<RewardHistoryResponse> boostList = statementResponseMap.getOrDefault(false, Collections.emptyList());
        return new RewardTransactionHistory(boostList, cashBackList);
    }

    private RewardHistoryResponse getRewardHisotry(RewardTransactionProjection transactionDetail) {
        RewardHistoryResponse rewardHistoryResponse = new RewardHistoryResponse();

        rewardHistoryResponse.setDescription("ElitePay: Redemption of amount Rs. "+transactionDetail.getCurrencyValue()+" at Jumpp Mobile App");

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
        }
    }
}
