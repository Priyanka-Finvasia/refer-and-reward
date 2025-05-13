package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ExpectationFailedException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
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
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
public class EarnCoinApiService {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final RandomNumberUtility randomNumberUtility;
    private final ReferAndRewardDataService referAndRewardDataService;
    private final ReferAndRewardRepository referAndRewardRepository;
    private final Converter converter;

    public EarnCoinApiService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig, RandomNumberUtility randomNumberUtility, ReferAndRewardDataService referAndRewardDataService, ReferAndRewardRepository referAndRewardRepository, Converter converter) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.randomNumberUtility = randomNumberUtility;
        this.referAndRewardDataService = referAndRewardDataService;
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

        CommonReferAndRewardResponse commonReferAndRewardResponse = referAndRewardDataService.makeApiCall(referAndRewardEarnCoinRequest, mobileNumber, propertiesConfig.getEarnCoinReferAndRewardApiUrl());

        if (commonReferAndRewardResponse == null) {
            throw new ExpectationFailedException(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
        }

        String responseCode = String.valueOf(commonReferAndRewardResponse.getResponseCode());

        if (Constants.StringConstants.HTTP_SUCCESS.equals(responseCode)) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "SUCCESS response received for mobileNumber={}, success Response={}", mobileNumber, commonReferAndRewardResponse);

            ReferAndReward referAndReward = new ReferAndReward();
            referAndReward.setActivityId(referAndRewardEarnCoinRequest.getRequestId());
            referAndReward.setEventType(Constants.StringConstants.GAMING);
            referAndReward.setTransactionType(Constants.StringConstants.GAMING);
            referAndReward.setTransactionSubType(CoinTransactionType.EARN.getValue());
            referAndReward.setRequestType(Constants.StringConstants.TRANSACTION_PROCESS);
            referAndReward.setTransactionAmount(String.valueOf(score));
            referAndReward.setMobileNumber(mobileNumber);

            Payload payload = commonReferAndRewardResponse.getPayload();

            if (payload != null && payload.getRewards() != null && !payload.getRewards().isEmpty()) {
                Reward reward = payload.getRewards().get(0);
                referAndReward.setDenomination(reward.getDenomination());
                referAndReward.setAccrualDate(converter.convertRewardReferDate(reward.getAccrualDate()));
                referAndReward.setExpiryDate(converter.convertRewardReferDate(reward.getExpiryDate()));
                referAndReward.setPointStatus(reward.getPointStatus());
                referAndReward.setOfferId(reward.getOfferId());
                referAndReward.setRewardType(reward.getKind());
                referAndReward.setCurrency(reward.getCurrency());
                referAndReward.setCurrencyValue(reward.getCurrencyValue());
                referAndRewardRepository.save(referAndReward);
            }

            return EarnCoinApiResponse.builder().message(commonReferAndRewardResponse.getMessage()).build();

        } else {
            String failureReason = commonReferAndRewardResponse.getPayload() != null ? commonReferAndRewardResponse.getPayload().getFailureReason() : "Unknown reason";

            loggerUtils.printLogStatement(LogLevelEnum.ERROR, "Failed to process event: mobileNumber={}, failureReason={}", mobileNumber, failureReason);
        }
        throw new ExpectationFailedException(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);

    }

}
