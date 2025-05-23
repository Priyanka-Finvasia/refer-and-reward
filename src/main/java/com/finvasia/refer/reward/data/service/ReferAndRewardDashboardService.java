package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.model.rr.ReferAndRewardSummary;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.DashboardResponse;
import com.finvasia.refer.reward.data.dto.DashboardSummary;
import com.finvasia.refer.reward.data.dto.ReferRewardDashboardResponse;
import com.finvasia.refer.reward.data.dto.RewardListRequest;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
public class ReferAndRewardDashboardService {

    private final ReferAndRewardRepository referAndRewardRepository;
    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;
    private final UserProfile userProfile;
    private final LoggerUtils loggerUtils;
    private final DateTimeUtils dateTimeUtils;
    private final PropertiesConfig propertiesConfig;
    private final DateTimeUtils referAndRewardDateTimeUtils;
    private Map<String,Object> referAndRewardData;
    public ReferAndRewardDashboardService(ReferAndRewardRepository referAndRewardRepository,
        RewardTransactionDetailRepository rewardTransactionDetailRepository, UserProfile userProfile,LoggerUtils loggerUtils,
        DateTimeUtils dateTimeUtils, PropertiesConfig propertiesConfig,
        DateTimeUtils referAndRewardDateTimeUtils, @Qualifier("referAndRewardData") Map<String, Object> referAndRewardData) {
        this.referAndRewardRepository = referAndRewardRepository;
        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
        this.userProfile = userProfile;
        this.loggerUtils = loggerUtils;
        this.dateTimeUtils = dateTimeUtils;
        this.propertiesConfig = propertiesConfig;
        this.referAndRewardDateTimeUtils = referAndRewardDateTimeUtils;
        this.referAndRewardData = referAndRewardData;
    }

    public DashboardResponse getReferAndRewardList(RewardListRequest rewardListRequest) {

        var mobileNumber = userProfile.getMobileNumber();

        var rewardsList = referAndRewardRepository.findIdsByMobileNumber(mobileNumber);

        if(CollectionUtils.isEmpty(rewardsList)) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO," No Rewards found : mobile_number: {} ", mobileNumber);

            return new DashboardResponse(null, Collections.emptyList());
        }

        var dashboardSummary = getDashboardSummary(rewardsList);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "mobile_number: {}: Reward List size: {}: ",mobileNumber,rewardsList.size());

        var transactionDetailsList = rewardTransactionDetailRepository.findByRewardIdInAndIsUnlockRewardStatusTrueAndIsRedeemedTrueAndIsEligibleForRetryFalse(rewardsList);
        Map<String,Object> rewardMessageDetailsMap =  referAndRewardData;

        if(CollectionUtils.isEmpty(transactionDetailsList)){

            loggerUtils.printLogStatement(LogLevelEnum.INFO," No Rewards found in transaction Details : mobile_number: {} ", mobileNumber);

            return new DashboardResponse(null, Collections.emptyList());
        }

        List<ReferRewardDashboardResponse> referRewardDashboardResponseList = transactionDetailsList.stream().map(rewardTransactionDetail -> {

                var referRewardDashboardResponse = new ReferRewardDashboardResponse();

                setReferAndRewardDashboardResponse(referRewardDashboardResponse, rewardTransactionDetail,rewardMessageDetailsMap);

                updateRewardExpiryDetails(referRewardDashboardResponse, rewardTransactionDetail);

                return referRewardDashboardResponse;
            }).toList();

        int start = Integer.parseInt(rewardListRequest.getPageNumber()) * Integer.parseInt(rewardListRequest.getPageSize());
        int end = Math.min(start + Integer.parseInt(rewardListRequest.getPageSize()), referRewardDashboardResponseList.size());

        List<ReferRewardDashboardResponse> referRewardDashboardResponseList1 = referRewardDashboardResponseList.subList(start, end).stream().sorted(Comparator.comparing(ReferRewardDashboardResponse::getReferRewardsId).reversed()).collect(
            Collectors.toList());

        return new DashboardResponse(dashboardSummary, referRewardDashboardResponseList1);
    }

    private void setReferAndRewardDashboardResponse(ReferRewardDashboardResponse referRewardDashboardResponse,RewardTransactionDetail rewardTransactionDetail, Map<String, Object> rewardMessageDetailsMap) {

        referRewardDashboardResponse.setReferRewardsId(rewardTransactionDetail.getId());
        Optional<ReferAndReward> referAndReward = referAndRewardRepository.findById(rewardTransactionDetail.getRewardId());

        if(referAndReward.isPresent()){
            rewardTransactionDetail.setRewardType(referAndReward.get().getEventType());
        }

        referRewardDashboardResponse.setRewardUnlock(rewardTransactionDetail.isUnlockRewardStatus());

        referRewardDashboardResponse.setCurrencyValue(Objects.requireNonNullElse(rewardTransactionDetail.getCurrencyValue(),BigDecimal.ZERO));

        if (isPointReward(rewardTransactionDetail.getRewardType())) {

            referRewardDashboardResponse.setRewardType(StringConstants.BOOST);

            referRewardDashboardResponse.setMessage((String) rewardMessageDetailsMap.get("boostMessage"));

        } else {
            referRewardDashboardResponse.setRewardType(StringConstants.CASH_BACK);

            referRewardDashboardResponse.setMessage((String) rewardMessageDetailsMap.get("cashBackMessage"));
        }
    }

    private DashboardSummary getDashboardSummary(Set<Long> referAndRewards) {

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Dashboard Summary: start");

        List<RewardTransactionDetail> referAndRewardSummaries = rewardTransactionDetailRepository.findByRewardIdInAndIsUnlockRewardStatusTrueAndIsRedeemedTrueAndIsEligibleForRetryFalse(referAndRewards);

        if(CollectionUtils.isEmpty(referAndRewardSummaries)){

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Summary Found by mobile_number : {} ",userProfile.getMobileNumber());

            return new DashboardSummary(BigDecimal.ZERO,BigDecimal.ZERO);

        }

        Map<String, BigDecimal> referAndRewardSummaryMap = referAndRewardSummaries.stream()

            .filter(summary -> summary.getCurrencyValue() != null).collect(Collectors.groupingBy(   summary -> {

                var isPoint = isPointReward(summary.getRewardType());

                    return isPoint ? StringConstants.BOOST : StringConstants.CASH_BACK;

                },Collectors.reducing( BigDecimal.ZERO, summary -> {

                        BigDecimal value = summary.getCurrencyValue();

                        return StringConstants.BURN.equalsIgnoreCase(summary.getTransactionType()) ? value.negate() : value;
                    }, BigDecimal::add
                )
            ));
        BigDecimal unlockedBoost =  referAndRewardSummaryMap.getOrDefault(StringConstants.BOOST,BigDecimal.ZERO);

        BigDecimal cashback =  referAndRewardSummaryMap.getOrDefault(StringConstants.CASH_BACK,BigDecimal.ZERO);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "unlockedBoost: {} | cashback: {}",unlockedBoost,cashback);

        return new DashboardSummary(unlockedBoost,cashback);
    }

    private boolean isPointReward(String rewardType) {
        return !StringUtils.hasText(rewardType) || StringConstants.POINT.equalsIgnoreCase(rewardType);
    }

    private void updateRewardExpiryDetails(ReferRewardDashboardResponse referRewardDashboardResponse, RewardTransactionDetail rewardTransactionDetail) {
        Date current = new Date();
        Date expiry = rewardTransactionDetail.getExpiryDate() != null ? rewardTransactionDetail.getExpiryDate() : referAndRewardDateTimeUtils.getExpireDateIfNull(rewardTransactionDetail.getCreatedOn());

        var daysLeft = referAndRewardDateTimeUtils.getRemainingDays(current, expiry);

        var  isExpired = referAndRewardDateTimeUtils.isExpiredRewards(current, expiry);

        referRewardDashboardResponse.setExpired(isExpired);

        referRewardDashboardResponse.setDayToExpire(String.valueOf(daysLeft));

        referRewardDashboardResponse.setExpiryDate(referAndRewardDateTimeUtils.getFormatsDate(expiry));
    }

    @Transactional
    public int unlockRewards(String referRewardsId) {
        RewardTransactionDetail rewardTransactionDetail = rewardTransactionDetailRepository.findById(Long.valueOf(referRewardsId)).orElseThrow(() -> new ValidationException(ReferAndRewardDataServiceErrorMessageCodeEnum.NO_REWARD_FOUND));

        Date rewardExpiredDate = Objects.isNull(rewardTransactionDetail.getExpiryDate()) ? dateTimeUtils.getExpireDateIfNull(rewardTransactionDetail.getCreatedOn()) :  rewardTransactionDetail.getExpiryDate();

        var isExpiredRewards = dateTimeUtils.isExpiredRewards(new Date(), rewardExpiredDate);
        var isRedeemed = !isExpiredRewards;

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG,"unlockRewardById :: Processing reward ID: {}", rewardTransactionDetail.getId());

        var result = referAndRewardRepository.updateRewardStatusById(StringConstants.UNLOCK_REWARD, isRedeemed, rewardTransactionDetail.getId());

        if (result > 0) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "User UnlockRewardStatus updated for the  {} ", result);
        }
        return result;
    }
}
