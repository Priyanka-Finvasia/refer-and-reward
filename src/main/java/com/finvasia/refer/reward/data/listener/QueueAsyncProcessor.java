package com.finvasia.refer.reward.data.listener;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.DigitalGoldQueueListenerModel;
import com.google.gson.Gson;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class QueueAsyncProcessor {

    private Gson gson;

    private RewardTransactionDetailRepository rewardTransactionDetailRepository;

    private LoggerUtils loggerUtils;

    public QueueAsyncProcessor(Gson gson, RewardTransactionDetailRepository rewardTransactionDetailRepository, LoggerUtils loggerUtils) {
        this.gson = gson;
        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
        this.loggerUtils = loggerUtils;
    }

    @Async
    public void processQueueData(String requestBody) {

        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "processQueueData :: received message: {}", requestBody);

        try {
            DigitalGoldQueueListenerModel digitalGoldQueueListenerModel = gson.fromJson(requestBody, DigitalGoldQueueListenerModel.class);

            if (digitalGoldQueueListenerModel == null) {
                loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                        "processQueueData :: parsed model is null");
                return;
            }

            String rewardTxnId = digitalGoldQueueListenerModel.getRewardTxnId();

            if (rewardTxnId == null) {
                loggerUtils.printLogStatement(LogLevelEnum.ERROR,
                        "processQueueData :: invalid data | rewardTxnId: {}, status: {}",
                        rewardTxnId);
                return;
            }

            Optional<RewardTransactionDetail> transactionDetail = rewardTransactionDetailRepository.findByTransactionId(rewardTxnId);

            if (transactionDetail.get().isGoldApproved()) {

                loggerUtils.printLogStatement(LogLevelEnum.INFO, "processQueueData :: Gold is already approved for transaction : {}", rewardTxnId);

                return ;
            }

            int updated = rewardTransactionDetailRepository.updateGoldApprovedStatusByTransactionId(rewardTxnId, true, transactionDetail.get().getGoldAmount());

                loggerUtils.printLogStatement(LogLevelEnum.INFO,
                        "processQueueData :: isGoldApproved updated to Success for rewardTxnId: {} | rows updated: {}",
                        rewardTxnId, updated);

        } catch (Exception e) {
            loggerUtils.printExceptionLogStatement(
                    LogLevelEnum.ERROR,
                    "processQueueData :: exception while processing message", e);
        }
    }
}
