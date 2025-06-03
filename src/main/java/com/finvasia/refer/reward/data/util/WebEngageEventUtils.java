package com.finvasia.refer.reward.data.util;

import com.finvasia.common.enums.ErrorMessageCodeEnum;
import com.finvasia.common.enums.InternalApiHeadersEnum;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.enums.ModuleNameEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.model.webEngage.WebEngageEventRequest;
import com.finvasia.common.utils.AwsSqsUtils;
import com.finvasia.common.utils.DateUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.nbdb.model.ReferAndReward.LkycEventData;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.enums.WebEngageEventType;
import com.google.gson.Gson;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.scheduling.annotation.Async;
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

    private final RestUtils restUtils;

    private final Gson gson;

    private final AwsSqsUtils awsSqsUtils;

    private final ReferAndRewardRepository referAndRewardRepository;


    private final Map<String, Object> referAndRewardFileMap;

    public WebEngageEventUtils(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig,
                               RestUtils restUtils, Gson gson, AwsSqsUtils awsSqsUtils,
                               ReferAndRewardRepository referAndRewardRepository,
                               @Qualifier("referAndRewardData") Map<String, Object> referAndRewardFileMap) {
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.restUtils = restUtils;
        this.gson = gson;
        this.awsSqsUtils = awsSqsUtils;
        this.referAndRewardRepository = referAndRewardRepository;
        this.referAndRewardFileMap = referAndRewardFileMap;
    }


    public void senWebEngageEvent(String mobileNumber, String title) {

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

            sendEventToWebEngage(propertiesConfig.getWebEngageEventsApiUrl(), webEngageEventRequest,
                    prepareHttpHeaderForInternalAPI());
            loggerUtils.printLogStatement(LogLevelEnum.DEBUG,
                    "triggered successfully due bill webEngageEvent {}", webEngageEventRequest);

        } catch (Exception e) {
            loggerUtils.printExceptionLogStatement(LogLevelEnum.ERROR,
                    "Bill payment success event sent to web engage failed ", e);
        }
    }

    @Async
    public void sendEventToWebEngage(String apiUrl, WebEngageEventRequest webEngageEventRequest,
                                     HttpHeaders httpHeaders) {

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG,
                "WebEngageUtils :: triggering sendEventToWebEngage {}, headers {}",
                webEngageEventRequest);

        int retryCount = 0;

        while (retryCount < propertiesConfig.getWebEngageMaxRetryAttempts() - 1) {

            try {

                loggerUtils.printLogStatement(LogLevelEnum.DEBUG,
                        "WebEngageUtils :: calling webEngage for {}th time, for cuid {}",
                        retryCount + 1, webEngageEventRequest.getUserId());

                restUtils.callRestApi(HttpMethod.POST, apiUrl, httpHeaders, webEngageEventRequest,
                        ErrorMessageCodeEnum.WEBENGAGAE_CALL_FAILURE, true);

                loggerUtils.printLogStatement(LogLevelEnum.DEBUG,
                        "WebEngageUtils :: triggered successfully sendEventToWebEngage {}");

                return;
            } catch (Exception e) {
                retryCount++;
                loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                        "WebEngageUtils :: exception encountered :  retryCount {}, for cuid {}",
                        retryCount, webEngageEventRequest.getUserId());
            }

        }

        try {

            loggerUtils.printLogStatement(LogLevelEnum.DEBUG,
                    "WebEngageUtils :: calling webEngage for last time, for cuid {}", retryCount + 1,
                    webEngageEventRequest.getUserId());

            restUtils.callRestApi(HttpMethod.POST, apiUrl, httpHeaders, webEngageEventRequest,
                    ErrorMessageCodeEnum.WEBENGAGAE_CALL_FAILURE, true);

        } catch (Exception e) {
            // insert event to sqs
            String eventString = gson.toJson(webEngageEventRequest);
            String queueUrl = propertiesConfig.getWebEngageFailedEventsSqsBaseUrl()
                    + propertiesConfig.getWebEngageFailedEventsQueueName();
            awsSqsUtils.sendMessageToSqs(eventString, queueUrl);

        }
    }


    private HttpHeaders prepareHttpHeaderForInternalAPI() {
        HttpHeaders header = new HttpHeaders();
        header.add(InternalApiHeadersEnum.API_KEY.getHeaderName(),
                propertiesConfig.getInternalApiKey());
        header.add(InternalApiHeadersEnum.API_SECRET.getHeaderName(),
                propertiesConfig.getInternalApiSecret());

        return header;
    }


    public void checkAndSendAggregatorEvent(String mobileNumber) {
        int linkedAccounts = referAndRewardRepository.countByEventTypeAndMobileNumber(
                WebEngageEventType.SA_AGGREGATOR.getValue(), mobileNumber);

        String mimiMumBankAccountLinked = (String) referAndRewardFileMap.get("bankAccountsLinked");

        if (linkedAccounts >= Integer.parseInt(mimiMumBankAccountLinked)) {
            senWebEngageEvent(mobileNumber, (String) referAndRewardFileMap.get("accountAggregatorTitle"));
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

            senWebEngageEvent(mobileNumber, (String) referAndRewardFileMap.get("lkycTitle"));
        }
    }
}
