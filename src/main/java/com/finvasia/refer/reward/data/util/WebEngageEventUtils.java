package com.finvasia.refer.reward.data.util;


import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.enums.ModuleNameEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.model.webEngage.WebEngageEventRequest;
import com.finvasia.common.utils.DateUtils;
import com.finvasia.common.utils.WebEngageUtils;
import com.finvasia.nbdb.model.rr.LkycEventData;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.enums.WebEngageEventType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

@Component
public class WebEngageEventUtils {

    private final LoggerUtils loggerUtils;

    private final PropertiesConfig propertiesConfig;

    private final ReferAndRewardRepository referAndRewardRepository;


    private final Map<String, Object> referAndRewardFileMap;

    private final WebEngageUtils webEngageUtils;

    public WebEngageEventUtils(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
            ReferAndRewardRepository referAndRewardRepository,
            @Qualifier("referAndRewardData") Map<String, Object> referAndRewardFileMap, WebEngageUtils webEngageUtils) {
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.referAndRewardRepository = referAndRewardRepository;
        this.referAndRewardFileMap = referAndRewardFileMap;
        this.webEngageUtils = webEngageUtils;
    }


    public void sendEventToWebEngageAndQueueOnFailure(String mobileNumber, String title) {

        try {

            Map<String, Object> webEngageEventData = new HashMap<>();
            webEngageEventData.put("message", StringConstants.CONGRATULATION_MESSAGE);
            webEngageEventData.put("title", title);

            DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern(
                    com.finvasia.common.constants.Constants.CommonConstants.WEB_ENGAGE_EVENT_TIME_DATE_FORMAT);
            ZonedDateTime eventDateTime = ZonedDateTime.now(ZoneId.of(
                    com.finvasia.common.constants.Constants.CommonConstants.WEB_ENGAGE_INDIAN_ZONE_ID));

            WebEngageEventRequest webEngageEventRequest = WebEngageEventRequest.builder()
                    .userId(mobileNumber).eventName("Rewards")
                    .eventTime(eventDateTime.format(dateTimeFormatter)).eventData(webEngageEventData).module(ModuleNameEnum.REFER_AND_REWARD.getValue())
                    .build();

            loggerUtils.printLogStatement(LogLevelEnum.DEBUG,
                    "triggering due bill webEngageEvent {}", webEngageEventRequest);

            String queueUrl = propertiesConfig.getWebEngageFailedEventsSqsBaseUrl() + propertiesConfig.getWebEngageFailedEventsQueueName();

            webEngageUtils.sendEventToWebEngageAsync(
                    webEngageEventRequest,
                    propertiesConfig.getWebEngageEventsApiUrl(),
                    queueUrl);

            loggerUtils.printLogStatement(LogLevelEnum.DEBUG,
                    "triggered successfully due bill webEngageEvent {}", webEngageEventRequest);

        } catch (Exception e) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.ERROR,
                    "Bill payment success event sent to web engage failed ", e);
        }
    }

    public void checkAndSendAggregatorEvent(String mobileNumber) {
        int linkedAccounts = referAndRewardRepository.countByEventTypeAndMobileNumber(
                WebEngageEventType.SA_AGGREGATOR.getValue(), mobileNumber);

        String mimiMumBankAccountLinked = (String) referAndRewardFileMap.get("bankAccountsLinked");

        if (linkedAccounts >= Integer.parseInt(mimiMumBankAccountLinked)) {
            sendEventToWebEngageAndQueueOnFailure(mobileNumber, (String) referAndRewardFileMap.get("accountAggregatorTitle"));
        }
    }

    public void sendLkycCompletionEvent(String mobileNumber) {
        LkycEventData lkycEventData = referAndRewardRepository.getFullKycAndOnboardingCreatedDate(
                mobileNumber);

        if (lkycEventData == null || lkycEventData.getFullKycDate() == null
                || lkycEventData.getOnboardingDate() == null)
            return;

        DateTimeFormatter formatter = new DateTimeFormatterBuilder().appendPattern(DateUtils.DEFAULT_FORMAT)
                .optionalStart().appendFraction(ChronoField.NANO_OF_SECOND, 1, 9, true).optionalEnd().toFormatter();

        LocalDateTime onBoardingCreatedOn = DateTimeUtils.convertDateToLocalDate(lkycEventData.getOnboardingDate().toString(), formatter);

        LocalDateTime fkyCreatedOn = DateTimeUtils.convertDateToLocalDate(lkycEventData.getFullKycDate().toString(), formatter);

        long fkycCompletedWithIn = ChronoUnit.MONTHS.between(onBoardingCreatedOn, fkyCreatedOn);

        String lkycCompletionMonthDuration = (String) referAndRewardFileMap.get("monthsAllowedForLkycCompletion");

        if (fkycCompletedWithIn <= Long.parseLong(lkycCompletionMonthDuration)) {

            sendEventToWebEngageAndQueueOnFailure(mobileNumber, (String) referAndRewardFileMap.get("lkycTitle"));
        }
    }
}
