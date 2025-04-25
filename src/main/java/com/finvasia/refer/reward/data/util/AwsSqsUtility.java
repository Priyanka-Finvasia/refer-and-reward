package com.finvasia.refer.reward.data.util;

import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.model.SendMessageRequest;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import org.springframework.stereotype.Component;

@Component
public class AwsSqsUtility {

    private final AmazonSQS amazonSqs;
    private final LoggerUtils loggerUtils;

    public AwsSqsUtility(AmazonSQS amazonSqs, LoggerUtils loggerUtils) {
        this.amazonSqs = amazonSqs;
        this.loggerUtils = loggerUtils;
    }
    public void sendMessageToSqs(String message, String queueUrl) {

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Sending messages to queue :: {}", queueUrl);

        SendMessageRequest sendMessageRequest = new SendMessageRequest().withQueueUrl(queueUrl)
                .withMessageGroupId("nb").withMessageBody(message);

        amazonSqs.sendMessage(sendMessageRequest);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Message sent to queue :: {}", queueUrl);

    }
}