package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ExpectationFailedException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.CommonReferAndRewardResponse;
import com.finvasia.refer.reward.data.dto.EarnCoinApiRequest;
import com.finvasia.refer.reward.data.dto.EarnCoinApiResponse;
import com.finvasia.refer.reward.data.dto.ReferAndRewardEarnCoinRequest;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

@Service
public class EarnCoinApiService {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final RandomNumberUtility randomNumberUtility;
    private final ReferAndRewardDataService referAndRewardDataService;

    public EarnCoinApiService(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig, RandomNumberUtility randomNumberUtility,
                              ReferAndRewardDataService referAndRewardDataService) {
        super();
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.randomNumberUtility = randomNumberUtility;
        this.referAndRewardDataService = referAndRewardDataService;
    }

    public EarnCoinApiResponse earnCoin(@Valid @NotNull EarnCoinApiRequest earnCoinApiRequest) {

        String mobileNumber = earnCoinApiRequest.getMobileNumber();
        LocalDate today = LocalDate.now();

        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String activityDate = today.format(dateFormatter);

        LocalTime now = LocalTime.now();
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("h:mm a");
        String activityTime = now.format(timeFormatter).toLowerCase();

        ReferAndRewardEarnCoinRequest referAndRewardEarnCoinRequest = ReferAndRewardEarnCoinRequest.builder().uniqueCustomerId(mobileNumber).pointTobePosted(earnCoinApiRequest.getScore())
                .reportIdentifier1(Constants.StringConstants.REPORT_IDENTIFIER_1)
                .reportIdentifier2(Constants.StringConstants.REPORT_IDENTIFIER_2).requestId(randomNumberUtility.getRandomNumberGenerate())
                .narration(Constants.StringConstants.NARRATION).activityDate(activityDate).activityTime(activityTime)
                .pointValidity(Constants.StringConstants.POINT_VALIDITY)
                .activityId(randomNumberUtility.getRandomNumberGenerate()).build();

        CommonReferAndRewardResponse commonReferAndRewardResponse = referAndRewardDataService.makeApiCall(
                referAndRewardEarnCoinRequest, mobileNumber,
                propertiesConfig.getEarnCoinReferAndRewardApiUrl());

        handleEarnCoinReferAndRewardResponse(commonReferAndRewardResponse, mobileNumber);

        return EarnCoinApiResponse.builder().message(commonReferAndRewardResponse.getMessage()).build();
    }

    private void handleEarnCoinReferAndRewardResponse(
            CommonReferAndRewardResponse response, String mobileNumber) {

        if (response == null) {
            throw new ExpectationFailedException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
        }

        String responseCode = String.valueOf(response.getResponseCode());
        if (Constants.StringConstants.HTTP_SUCCESS.equals(responseCode)) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO,
                    "SUCCESS response received for mobileNumber={}, success Response={}",
                    mobileNumber, response);
            return;
        }

        String failureReason = response.getPayload() != null
                ? response.getPayload().getFailureReason()
                : "Unknown reason";

        loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                "Failed to process event: mobileNumber={}, failureReason={}",
                mobileNumber, failureReason);

        throw new ExpectationFailedException(
                ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
    }

}
