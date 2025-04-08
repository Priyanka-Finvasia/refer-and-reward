package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.model.ReferAndRewardSummary;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.DashboardResponse;
import com.finvasia.refer.reward.data.dto.DashboardSummary;
import com.finvasia.refer.reward.data.dto.ReferRewoardDashBoardResponse;
import com.finvasia.refer.reward.data.dto.RewardListRequest;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import org.apache.tomcat.util.buf.StringCache;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;

@Service
public class ReferAndRewardDashboardService {

    private final ReferAndRewardRepository referAndRewardRepository;
    private final UserProfile userProfile;
    private final LoggerUtils loggerUtils;

    private final PropertiesConfig propertiesConfig;

    public ReferAndRewardDashboardService(ReferAndRewardRepository referAndRewardRepository, UserProfile userProfile,LoggerUtils loggerUtils,PropertiesConfig propertiesConfig) {
        this.referAndRewardRepository = referAndRewardRepository;
        this.userProfile = userProfile;
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
    }

    public DashboardResponse getReferAndRewardList(RewardListRequest rewardListRequest) {
        int pageNumber = Math.max(rewardListRequest.getPageNumber() - 1, 0);
        Pageable pageable = PageRequest.of(pageNumber, rewardListRequest.getPageSize(), Sort.by(Sort.Direction.DESC, "id"));

        String mobileNumber = userProfile.getMobileNumber();
        Page<ReferAndReward> referAndRewards = referAndRewardRepository.findByMobileNumber(mobileNumber, pageable);
        List<ReferAndReward> rewardsList = referAndRewards.getContent();

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Reward List size: {}", rewardsList.size());

        List<ReferRewoardDashBoardResponse> dashboardList = rewardsList.stream()
            .map(reward -> {

                ReferRewoardDashBoardResponse referRewoardDashBoardResponse = new ReferRewoardDashBoardResponse();

                referRewoardDashBoardResponse.setReferRewardsId(String.valueOf(reward.getId()));

                referRewoardDashBoardResponse.setRewardEventType(reward.getEventType());

                referRewoardDashBoardResponse.setRewardLocked(reward.isUnlockRewardStatus());

                boolean isPointReward = StringConstants.POINT.equalsIgnoreCase(reward.getRewardType()) || StringUtils.hasText(reward.getRewardType());

                if (isPointReward) {

                    referRewoardDashBoardResponse.setRewardType(StringConstants.BOOST);

                    referRewoardDashBoardResponse.setMessage(propertiesConfig.getEarnBoostMessageDetails());

                } else {

                    referRewoardDashBoardResponse.setRewardType(StringConstants.CASH_BACK);

                    referRewoardDashBoardResponse.setMessage(propertiesConfig.getEarnCashbackMessageDetails());
                }

                updateRewardExpiryDetails(referRewoardDashBoardResponse, reward);
                return referRewoardDashBoardResponse;
            }).collect(Collectors.toList());

        DashboardSummary summary =  getDashboardSummay();
        DashboardResponse dashboardResponse = new DashboardResponse(summary, dashboardList);
        return dashboardResponse;
    }

    private DashboardSummary getDashboardSummay() {

        List<ReferAndRewardSummary> referAndRewardSummaries = referAndRewardRepository.findAllUnlockRewardsByMobileNumber(userProfile.getMobileNumber(),true);

        Map<String, BigDecimal> rewardSums = referAndRewardSummaries.stream()
            .filter(summary -> summary.getCurrencyValue() != null).collect(Collectors.groupingBy(
                summary -> {

                    boolean isPoint = StringConstants.POINT.equalsIgnoreCase(summary.getRewardType())
                        || StringUtils.hasText(summary.getRewardType());
                    return isPoint ? StringConstants.BOOST : StringConstants.CASH_BACK;

                },
                Collectors.reducing(BigDecimal.ZERO, ReferAndRewardSummary::getCurrencyValue, BigDecimal::add)
            ));
        BigDecimal unlockedBoost =  rewardSums.getOrDefault(StringConstants.BOOST,BigDecimal.ZERO);
        BigDecimal cashback =  rewardSums.getOrDefault(StringConstants.CASH_BACK,BigDecimal.ZERO);
        DashboardSummary dashboardSummary = new DashboardSummary(unlockedBoost,cashback);
        return dashboardSummary;
    }


    private void updateRewardExpiryDetails(ReferRewoardDashBoardResponse referRewoardDashBoardResponse, ReferAndReward reward) {
        Date current = new Date();
        Date expiry = reward.getExpiryDate() != null ? reward.getExpiryDate() : DateTimeUtils.getExpireDateIfNull(reward.getCreatedOn(), loggerUtils);

        long daysLeft = DateTimeUtils.getRemainingDays(current, expiry);
        boolean isExpired;

        int maxDayLimit = Integer.parseInt(propertiesConfig.getRewardsExpiredMaxDay());

        if (daysLeft > maxDayLimit) {
            isExpired = true;
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Reward expired - Days Left [{}] ", daysLeft);
        } else {
            isExpired = DateTimeUtils.isExpiredRewards(current, expiry);
        }

        referRewoardDashBoardResponse.setExpired(isExpired);
        referRewoardDashBoardResponse.setDayToExipred(String.valueOf(daysLeft));
        referRewoardDashBoardResponse.setExpiryDate(DateTimeUtils.getFormateDate(expiry));
    }
}
