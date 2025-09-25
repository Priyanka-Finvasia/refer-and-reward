package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ExpectationFailedException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.CommonReferAndRewardResponse;
import com.finvasia.refer.reward.data.dto.EarnCoinApiRequest;
import com.finvasia.refer.reward.data.dto.EarnCoinApiResponse;
import com.finvasia.refer.reward.data.dto.ReferAndRewardEarnCoinRequest;
import com.finvasia.refer.reward.data.enums.CoinTransactionType;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.model.Payload;
import com.finvasia.refer.reward.data.model.Reward;
import com.finvasia.refer.reward.data.util.Converter;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
public class EarnCoinApiService {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final RandomNumberUtility randomNumberUtility;
    @Lazy
    @Autowired
    private ReferAndRewardDataService referAndRewardDataService;

    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;
    private final ReferAndRewardRepository referAndRewardRepository;
    private final Converter converter;

    public EarnCoinApiService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
            RandomNumberUtility randomNumberUtility,
            RewardTransactionDetailRepository rewardTransactionDetailRepository,
            ReferAndRewardRepository referAndRewardRepository, Converter converter) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.randomNumberUtility = randomNumberUtility;

        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
        this.referAndRewardRepository = referAndRewardRepository;
        this.converter = converter;
    }

    public EarnCoinApiResponse earnCoin(EarnCoinApiRequest earnCoinApiRequest) {

        String mobileNumber = earnCoinApiRequest.getMobileNumber();

        String activityDate = LocalDate.now()
                .format(DateTimeFormatter.ofPattern(Constants.StringConstants.DATE_FORMATTER, Locale.ENGLISH));
        String activityTime = LocalTime.now()
                .format(DateTimeFormatter.ofPattern(Constants.StringConstants.TIME_FORMATTER))
                .toLowerCase();

        int score = converter.calculateScoreWithRewards(Integer.parseInt(earnCoinApiRequest.getScore()));

        ReferAndRewardEarnCoinRequest referAndRewardEarnCoinRequest = ReferAndRewardEarnCoinRequest.builder().uniqueCustomerId(mobileNumber).pointTobePosted(score).reportIdentifier1(Constants.StringConstants.REPORT_IDENTIFIER_1).reportIdentifier2(Constants.StringConstants.REPORT_IDENTIFIER_2).requestId(randomNumberUtility.getRandomNumberGenerate()).narration(Constants.StringConstants.NARRATION).activityDate(activityDate).activityTime(activityTime).pointValidity(Constants.StringConstants.POINT_VALIDITY).activityId(randomNumberUtility.getRandomNumberGenerate()).build();

        CommonReferAndRewardResponse commonReferAndRewardResponse = referAndRewardDataService.callVendorApi(referAndRewardEarnCoinRequest, mobileNumber, propertiesConfig.getEarnCoinReferAndRewardApiUrl());

        if (commonReferAndRewardResponse == null) {
            throw new ExpectationFailedException(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
        }

        String responseCode = String.valueOf(commonReferAndRewardResponse.getResponseCode());

        if (Constants.StringConstants.HTTP_SUCCESS.equals(responseCode)) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "SUCCESS response received for mobileNumber={}, success Response={}", mobileNumber, commonReferAndRewardResponse);

            ReferAndReward referAndReward = referAndRewardRepository.findByEventTypeAndMobileNumber(Constants.StringConstants.GAMING, mobileNumber)
                    .orElseGet(() -> {
                        ReferAndReward referAndReward1 = new ReferAndReward();
                        referAndReward1.setMobileNumber(mobileNumber);
                        referAndReward1.setEventType(Constants.StringConstants.GAMING);
                        referAndReward1.setRequestType(Constants.StringConstants.TRANSACTION_PROCESS);
                        return referAndRewardRepository.save(referAndReward1);
                    });

            // Step 2: Prepare RewardTransactionDetail
            RewardTransactionDetail rewardTransactionDetail = new RewardTransactionDetail();
            rewardTransactionDetail.setActivityId(referAndRewardEarnCoinRequest.getRequestId());
            rewardTransactionDetail.setTransactionType(Constants.StringConstants.GAMING);
            rewardTransactionDetail.setTransactionSubType(CoinTransactionType.EARN.getValue());
            rewardTransactionDetail.setTransactionAmount(BigDecimal.valueOf(score));
            rewardTransactionDetail.setReward(referAndReward);

            // Step 3: Enrich with Payload data
            Payload payload = commonReferAndRewardResponse.getPayload();
            if (payload != null && payload.getRewards() != null && !payload.getRewards().isEmpty()) {
                Reward reward = payload.getRewards().get(0);
                rewardTransactionDetail.setDenomination(reward.getDenomination());
                rewardTransactionDetail.setAccrualDate(converter.convertRewardReferDate(reward.getAccrualDate()));
                rewardTransactionDetail.setExpiryDate(converter.convertRewardReferDate(reward.getExpiryDate()));
                rewardTransactionDetail.setPointStatus(reward.getPointStatus());
                rewardTransactionDetail.setOfferId(reward.getOfferId());
                rewardTransactionDetail.setRewardType(reward.getKind());
                rewardTransactionDetail.setCurrency(reward.getCurrency());
                rewardTransactionDetail.setCurrencyValue(reward.getCurrencyValue());

                rewardTransactionDetailRepository.save(rewardTransactionDetail);
            }

            return EarnCoinApiResponse.builder().message(commonReferAndRewardResponse.getMessage()).build();

        } else {
            String failureReason = commonReferAndRewardResponse.getPayload() != null ? commonReferAndRewardResponse.getPayload().getFailureReason() : "Unknown reason";

            loggerUtils.printLogStatement(LogLevelEnum.ERROR, "Failed to process event: mobileNumber={}, failureReason={}", mobileNumber, failureReason);
        }
        throw new ExpectationFailedException(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);

    }

}
