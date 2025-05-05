package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.model.ReferAndReward.ReferAndRewardSummary;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;

import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.DashboardResponse;

import com.finvasia.refer.reward.data.dto.DashboardSummary;
import com.finvasia.refer.reward.data.dto.ReferRewardDashboardResponse;
import com.finvasia.refer.reward.data.dto.RewardListRequest;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
public class ReferAndRewardDashboardService {

    private final ReferAndRewardRepository referAndRewardRepository;
    private final UserProfile userProfile;
    private final LoggerUtils loggerUtils;

    private final PropertiesConfig propertiesConfig;
    private final DateTimeUtils referAndRewardDateTimeUtils;
    private Map<String,Object> referAndRewardData;
    public ReferAndRewardDashboardService(ReferAndRewardRepository referAndRewardRepository, UserProfile userProfile,LoggerUtils loggerUtils,PropertiesConfig propertiesConfig,
        DateTimeUtils referAndRewardDateTimeUtils, @Qualifier("referAndRewardData") Map<String, Object> referAndRewardData) {
        this.referAndRewardRepository = referAndRewardRepository;
        this.userProfile = userProfile;
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.referAndRewardDateTimeUtils = referAndRewardDateTimeUtils;
        this.referAndRewardData = referAndRewardData;
    }

    public DashboardResponse getReferAndRewardList(RewardListRequest rewardListRequest) {

        int pageNumber = Integer.parseInt(rewardListRequest.getPageNumber());
        int pageSize = Integer.parseInt(rewardListRequest.getPageSize());

        DashboardSummary dashboardSummary = getDashboardSummary();

        Pageable pageable = PageRequest.of(pageNumber, pageSize, Sort.by(Sort.Direction.DESC, "id"));

        String mobileNumber = userProfile.getMobileNumber();

        Page<ReferAndReward> referAndRewards = referAndRewardRepository.findByMobileNumber(mobileNumber, pageable);

        if(referAndRewards.isEmpty()){

            loggerUtils.printLogStatement(LogLevelEnum.INFO, " No Rewards found : mobile_number :: {} ", mobileNumber);

          return new DashboardResponse(dashboardSummary, Collections.emptyList());
        }

        List<ReferAndReward> rewardsList = referAndRewards.getContent();

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "mobile_number :: {} :: Reward List size: {} :: ",mobileNumber,rewardsList.size());
        Map<String,Object> rewardMessageDetailsMap =  referAndRewardData;
        List<ReferRewardDashboardResponse> referRewardDashboardResponseList = rewardsList.stream() .map(referAndReward -> {

                ReferRewardDashboardResponse referRewardDashboardResponse = new ReferRewardDashboardResponse();

                referRewardDashboardResponse.setReferRewardsId(referAndReward.getId());

                referRewardDashboardResponse.setRewardEventType(referAndReward.getEventType());

                referRewardDashboardResponse.setRewardUnlock(referAndReward.isUnlockRewardStatus());

                referRewardDashboardResponse.setCurrencyValue(Objects.nonNull(referAndReward.getCurrencyValue()) ? referAndReward.getCurrencyValue() : BigDecimal.ZERO);

                if (isPointReward(referAndReward.getRewardType())) {

                    referRewardDashboardResponse.setRewardType(StringConstants.BOOST);
                    String earnBoostMessage = (String) rewardMessageDetailsMap.get("boostMessage");
                    referRewardDashboardResponse.setMessage(earnBoostMessage);

                } else {

                    referRewardDashboardResponse.setRewardType(StringConstants.CASH_BACK);
                    String cashBackMessage = (String) rewardMessageDetailsMap.get("cashBackMessage");
                    referRewardDashboardResponse.setMessage(cashBackMessage);
                }

                updateRewardExpiryDetails(referRewardDashboardResponse, referAndReward);

                return referRewardDashboardResponse;
            }).sorted(Comparator.comparing(ReferRewardDashboardResponse::isRewardUnlock)).toList();

        return new DashboardResponse(dashboardSummary, referRewardDashboardResponseList);
    }

    private DashboardSummary getDashboardSummary() {

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Dashboard Summary :: start");

        List<ReferAndRewardSummary> referAndRewardSummaries = referAndRewardRepository.findByMobileNumberAndIsUnlockRewardStatusAndIsRedeemed(userProfile.getMobileNumber());

        if(CollectionUtils.isEmpty(referAndRewardSummaries)){

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "No Summary Found :: BootPoint :: {} and CashBack :: {} ",0,0);

            return new DashboardSummary(BigDecimal.ZERO,BigDecimal.ZERO);

        }
        Map<String, BigDecimal> referAndRewardSummaryMap = referAndRewardSummaries.stream().filter(summary -> summary.getCurrencyValue() != null).collect(Collectors.groupingBy(
                summary -> {

                    boolean isPoint = isPointReward(summary.getRewardType());
                    return isPoint ? StringConstants.BOOST : StringConstants.CASH_BACK;

                },
                Collectors.reducing(BigDecimal.ZERO, ReferAndRewardSummary::getCurrencyValue, BigDecimal::add)
            ));
        BigDecimal unlockedBoost =  referAndRewardSummaryMap.getOrDefault(StringConstants.BOOST,BigDecimal.ZERO);

        BigDecimal cashback =  referAndRewardSummaryMap.getOrDefault(StringConstants.CASH_BACK,BigDecimal.ZERO);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "unlockedBoost :: {} ::  cashback :: {}",unlockedBoost,cashback);

        return new DashboardSummary(unlockedBoost,cashback);
    }

    private boolean isPointReward(String rewardType) {
        return !StringUtils.hasText(rewardType) || StringConstants.POINT.equalsIgnoreCase(rewardType);
    }

    private void updateRewardExpiryDetails(
        ReferRewardDashboardResponse referRewardDashboardResponse, ReferAndReward reward) {
        Date current = new Date();
        Date expiry = reward.getExpiryDate() != null ? reward.getExpiryDate() : referAndRewardDateTimeUtils.getExpireDateIfNull(reward.getCreatedOn(), loggerUtils,propertiesConfig.getRewardsExpiredMaxDay());

        long daysLeft = referAndRewardDateTimeUtils.getRemainingDays(current, expiry);

        boolean  isExpired = referAndRewardDateTimeUtils.isExpiredRewards(current, expiry);

        referRewardDashboardResponse.setExpired(isExpired);

        referRewardDashboardResponse.setDayToExpire(String.valueOf(daysLeft));

        referRewardDashboardResponse.setExpiryDate(referAndRewardDateTimeUtils.getFormateDate(expiry));
    }
}
