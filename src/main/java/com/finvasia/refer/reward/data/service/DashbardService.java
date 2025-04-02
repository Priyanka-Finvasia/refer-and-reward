package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.dto.BalanceCheckRequest;
import com.finvasia.refer.reward.data.dto.CheckBalanceDataResponse;
import com.finvasia.refer.reward.data.dto.DashboardResponse;
import com.finvasia.refer.reward.data.dto.ReferRewoardDashBoardResponse;
import com.finvasia.refer.reward.data.dto.RewardListRequest;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.DateTimeUtils;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

    public DashbardService(ReferAndRewardRepository referAndRewardRepository,
        UserProfile userProfile, LoggerUtils loggerUtils, BurnCoinApiService burnCoinApiService) {
        this.referAndRewardRepository = referAndRewardRepository;
        this.userProfile = userProfile;
        this.loggerUtils = loggerUtils;
        this.burnCoinApiService = burnCoinApiService;
    }

    public DashboardResponse getReferAndRewardList(RewardListRequest rewardListRequest) {
        DashboardResponse dashboardResponse = new DashboardResponse();
        int pageNumber = Math.max(rewardListRequest.getPageNumber() - 1, 0);
        Pageable pageable = PageRequest.of(pageNumber, rewardListRequest.getPageSize(),  Sort.by(Direction.DESC,"id"));

        Page<ReferAndReward> referAndRewards = referAndRewardRepository.findByMobileNumber("7347001585", pageable);

        loggerUtils.printLogStatement(LogLevelEnum.INFO,"User Mobile number :: {} ",userProfile.getMobileNumber());
        BalanceCheckRequest balanceCheckRequest = new BalanceCheckRequest("8557037353");

        CheckBalanceDataResponse checkBalanceDataResponse = burnCoinApiService.getBalanceCheck(balanceCheckRequest);

        List<ReferAndReward> referAndRewardsList = referAndRewards.getContent();
        List<ReferRewoardDashBoardResponse> dashboardResponseList = new ArrayList<>();
        if (!CollectionUtils.isEmpty(referAndRewardsList)) {
                 referAndRewardsList.forEach(referAndReward -> setDashboardResponse(referAndReward,dashboardResponseList));
        }
        dashboardResponse.setBoost(Objects.nonNull(checkBalanceDataResponse) ? checkBalanceDataResponse.getBalance() : "0");
        dashboardResponse.setCashback("0");
        dashboardResponse.setReferRewoardList(dashboardResponseList);
        return dashboardResponse;
    }

    private void setDashboardResponse(ReferAndReward referAndReward, List<ReferRewoardDashBoardResponse> dashboardResponseList) {

        ReferRewoardDashBoardResponse referRewoardDashBoardResponse = new ReferRewoardDashBoardResponse();
        referRewoardDashBoardResponse.setReferRewardsId(String.valueOf(referAndReward.getId()));
        referRewoardDashBoardResponse.setPoint(referAndReward.getRewardType());
        referRewoardDashBoardResponse.setRewardStatus(referAndReward.getPointStatus());
        String rewardDetails = null;
        if (StringUtils.hasText(referAndReward.getCurrency())) {
            String offerId = referAndReward.getCurrencyValue() + referAndReward.getOfferId().replace("_"," ");
            if (referAndReward.getCurrency().startsWith("INR")) {
                rewardDetails =  "rs" + offerId;
            } else {
                rewardDetails = offerId;
            }
        }
        referRewoardDashBoardResponse.setRewardDetails(rewardDetails);
        if(Objects.nonNull(referAndReward.getExpiryDate())){
            referRewoardDashBoardResponse.setExpiryDate(referAndReward.getExpiryDate().toString());
            boolean isExpired = DateTimeUtils.isExpiredRewards(new Date(),referAndReward.getExpiryDate());
            referRewoardDashBoardResponse.setExpired(isExpired);
            if(Objects.nonNull(referAndReward.getAccrualDate())){
               // long dayToExipred = DateTimeUtils.getRemainingDays(referAndReward.getAccrualDate(),referAndReward.getExpiryDate());
               // referRewoardDashBoardResponse.setDayToExipred(String.valueOf(dayToExipred));
            }
        }

        dashboardResponseList.add(referRewoardDashBoardResponse);
    }
}
