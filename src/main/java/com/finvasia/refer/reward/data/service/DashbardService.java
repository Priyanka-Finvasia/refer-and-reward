package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.DashboardResponse;
import com.finvasia.refer.reward.data.dto.DashboardSummary;
import com.finvasia.refer.reward.data.dto.ReferRewoardDashBoardResponse;
import com.finvasia.refer.reward.data.dto.RewardListRequest;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
public class DashbardService {

    private final ReferAndRewardRepository referAndRewardRepository;

    private final UserProfile userProfile;

    private final LoggerUtils loggerUtils;

    private final BurnCoinApiService burnCoinApiService;

    private final PropertiesConfig propertiesConfig;

    public DashbardService(ReferAndRewardRepository referAndRewardRepository,
        UserProfile userProfile, LoggerUtils loggerUtils, BurnCoinApiService burnCoinApiService,
        PropertiesConfig propertiesConfig) {
        this.referAndRewardRepository = referAndRewardRepository;
        this.userProfile = userProfile;
        this.loggerUtils = loggerUtils;
        this.burnCoinApiService = burnCoinApiService;
        this.propertiesConfig = propertiesConfig;
    }

    public DashboardResponse getReferAndRewardList(RewardListRequest rewardListRequest) {

        DashboardResponse dashboardResponse = new DashboardResponse();

        int pageNumber = Math.max(rewardListRequest.getPageNumber() - 1, 0);

        Pageable pageable = PageRequest.of(pageNumber, rewardListRequest.getPageSize(),  Sort.by(Direction.DESC,"id"));

        Page<ReferAndReward> referAndRewards = referAndRewardRepository.findByMobileNumber(userProfile.getMobileNumber(), pageable);

        loggerUtils.printLogStatement(LogLevelEnum.INFO,"User Mobile number :: {} ",userProfile.getMobileNumber());

        List<ReferAndReward> referAndRewardsList = referAndRewards.getContent();

        loggerUtils.printLogStatement(LogLevelEnum.INFO,"reward List size :: {}",referAndRewardsList.size());

        List<ReferRewoardDashBoardResponse> dashboardResponseList = new ArrayList<>();

        BigDecimal unlockedBoostPoint = BigDecimal.ZERO;

        BigDecimal cashBack =  BigDecimal.ZERO;

        if (!CollectionUtils.isEmpty(referAndRewardsList)) {

                 for(ReferAndReward referAndReward : referAndRewardsList){

                     ReferRewoardDashBoardResponse referRewoardDashBoardResponse = new ReferRewoardDashBoardResponse();

                     referRewoardDashBoardResponse.setReferRewardsId(String.valueOf(referAndReward.getId()));

                     referRewoardDashBoardResponse.setRewardEventType(referAndReward.getEventType());

                     referRewoardDashBoardResponse.setRewardStatus(referAndReward.isUnlockRewardStatus());

                     if (StringUtils.hasText(referAndReward.getCurrency())) {

                         if (StringConstants.POINT.equalsIgnoreCase(referAndReward.getRewardType())) {

                             referRewoardDashBoardResponse.setRewardType(StringConstants.BOOST);

                             if (referAndReward.getCurrencyValue().compareTo(BigDecimal.ZERO) > 0 && !referAndReward.isUnlockRewardStatus()) {

                               unlockedBoostPoint =  unlockedBoostPoint.add(referAndReward.getCurrencyValue());

                                 loggerUtils.printLogStatement(LogLevelEnum.INFO,"unloack boost point :: {} and rewards unloack status :: {}",unlockedBoostPoint,referAndReward.isUnlockRewardStatus());

                                 referRewoardDashBoardResponse.setMessage("");

                             }
                         } else {

                             referRewoardDashBoardResponse.setRewardType(StringConstants.CASH_BACK);

                             referRewoardDashBoardResponse.setMessage("");

                             if (referAndReward.getCurrencyValue().compareTo(BigDecimal.ZERO) > 0 && !referAndReward.isUnlockRewardStatus()) {

                            cashBack =  cashBack.add(referAndReward.getCurrencyValue());

                            loggerUtils.printLogStatement(LogLevelEnum.INFO,"unloack boost point :: {} and rewards unloack status :: {}",cashBack,referAndReward.isUnlockRewardStatus());
                             }

                         }

                     }

                     if(Objects.nonNull(referAndReward.getExpiryDate())){

                         referRewoardDashBoardResponse.setExpiryDate(referAndReward.getExpiryDate().toString());

                         isRewardExpired(referRewoardDashBoardResponse,referAndReward);
                     }
                     dashboardResponseList.add(referRewoardDashBoardResponse);
                 }
        }

        DashboardSummary dashboardSummary = new DashboardSummary(String.valueOf(unlockedBoostPoint),String.valueOf(cashBack));

        dashboardResponse.setSummary(dashboardSummary);

        dashboardResponse.setReferRewoardList(dashboardResponseList);

        return dashboardResponse;
    }

    private void isRewardExpired(ReferRewoardDashBoardResponse referRewoardDashBoardResponse, ReferAndReward referAndReward) {

        long dayToExpired = referAndReward.isUnlockRewardStatus() ?  DateTimeUtils.getRemainingDays(new Date(),referAndReward.getExpiryDate()) : 0;

        loggerUtils.printLogStatement(LogLevelEnum.INFO,"remaining days to expired the rewards :: {}",dayToExpired);

        if(dayToExpired > Integer.parseInt(propertiesConfig.getRewardsExpiredMaxDay())) {

            loggerUtils.printLogStatement(LogLevelEnum.INFO,"day to expired is greater then :: {}",propertiesConfig.getRewardsExpiredMaxDay());

            referRewoardDashBoardResponse.setExpired(true);

        }else{

            boolean isExpired =  DateTimeUtils.isExpiredRewards(new Date(),referAndReward.getExpiryDate());

            loggerUtils.printLogStatement(LogLevelEnum.INFO,"remaining days to expired the rewards :: {}",dayToExpired);

            referRewoardDashBoardResponse.setExpired(isExpired);
        }
        referRewoardDashBoardResponse.setDayToExipred(String.valueOf(dayToExpired));
    }
}
