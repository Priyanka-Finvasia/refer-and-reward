package com.finvasia.refer.reward.data.listener;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import io.awspring.cloud.sqs.annotation.SqsListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class QueueListener {

    private final LoggerUtils loggerUtils;

    @SuppressWarnings("squid:S1068")
    private final PropertiesConfig propertiesConfig;

    private final QueueAsyncProcessor queueAsyncProcessor;

    public QueueListener(LoggerUtils loggerUtils, PropertiesConfig propertiesConfig, QueueAsyncProcessor queueAsyncProcessor) {
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.queueAsyncProcessor = queueAsyncProcessor;
    }

    @SqsListener(value = "#{propertiesConfig.getDigitalGoldRewardQueueUrl()}")
    public void sqsEventListener(@Payload String sqsQueueRequest) {

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "Webhook SQS event received : {}", sqsQueueRequest);

        queueAsyncProcessor.processQueueData(sqsQueueRequest);

    }
}
