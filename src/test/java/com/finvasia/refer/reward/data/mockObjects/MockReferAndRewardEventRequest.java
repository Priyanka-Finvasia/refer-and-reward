package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.model.rr.ReferAndRewardSummary;
import com.finvasia.nbdb.model.rr.RewardTransactionProjection;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import com.finvasia.refer.reward.data.dto.RewardEventRequest;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MockReferAndRewardEventRequest {

    public RewardEventRequest getRewardEventRequest() {

        RewardEventRequest rewardEventRequest = new RewardEventRequest();
        rewardEventRequest.setModuleType(StringConstants.BBPS);
        rewardEventRequest.setEventType("BILL_PAYMENT");
        rewardEventRequest.setMobileNumber("9876543210");
        return rewardEventRequest;
    }


    public RewardEventRequest getBankEventRequest() {
        RewardEventRequest rewardEventRequest = new RewardEventRequest();
        rewardEventRequest.setModuleType(StringConstants.BANK);
        rewardEventRequest.setEventType("Bank Transfer");
        rewardEventRequest.setMobileNumber("9876543210");
        return rewardEventRequest;
    }

    public String getMockStringContent() {
        return "{\"BBPS\":{\"SUBTYPE1\":\"50\",\"BillPayments\":[\"1\",\"2\"]},\"BANK\":{\"TRANSFER\":\"50\"}}";
    }

    public Map<String, Object> getMockBbpsCriteria() {
        Map<String, Object> bbpsCriteria = new HashMap<>();
        bbpsCriteria.put("Insurance", "5000.00");
        bbpsCriteria.put("Housing", "3000");
        bbpsCriteria.put("Club", "50000");
        bbpsCriteria.put("Education_Fees", "50000");
        bbpsCriteria.put("BillPayments", List.of("1", "2"));
        return bbpsCriteria;
    }

    public ReferAndReward getReferAndReward() {
        List<RewardTransactionDetail> transactionDetailList = new ArrayList<>();
        RewardTransactionDetail transactionDetail = new RewardTransactionDetail();
        transactionDetail.setId(1l);
        transactionDetail.setEligibleForReferAndReward(true);
        transactionDetailList.add(transactionDetail);

        return ReferAndReward.builder().id(1l).transactionDetailList(transactionDetailList).eventType("Bank Transfer").build();
    }

    public TransactionHistoryRequest getTransactionHistoryRequest() {
        TransactionHistoryRequest transactionHistoryRequest = new TransactionHistoryRequest();
        transactionHistoryRequest.setPageNumber("0");
        transactionHistoryRequest.setPageSize("10");
        return transactionHistoryRequest;
    }

    public List<ReferAndReward> getRewardList() {
        ReferAndReward referAndReward1 = new ReferAndReward();
        referAndReward1.setId(1L);
        ReferAndReward referAndReward2 = new ReferAndReward();
        referAndReward2.setId(2L);
        return Arrays.asList(referAndReward1, referAndReward2);
    }


    public RewardTransactionProjection createMockProjection(String rewardType, BigDecimal value) {
        return new RewardTransactionProjection() {
            @Override
            public String getRewardType() {
                return rewardType;
            }

            @Override
            public Date getExpiryDate() {
                return null;
            }

            @Override
            public String getRewardMessageId() {
                return "";
            }

            @Override
            public BigDecimal getDenomination() {
                return value;
            }

            @Override
            public BigDecimal getGoldAmount() {
                return null;
            }

            @Override
            public String getTransactionType() {
                return "null";
            }

            @Override
            public BigDecimal getCurrencyValue() {
                return BigDecimal.ZERO;
            }

            @Override
            public String getCreatedOn() {
                return new Date().toString();
            }

            @Override
            public Long getId() {
                return 1l;
            }
        };
    }

    public List<ReferAndRewardSummary> getSummaryList() {
        ReferAndRewardSummary summary = new ReferAndRewardSummary() {
            @Override
            public String getRewardType() {
                return "REFERRAL";
            }

            @Override
            public BigDecimal getCurrencyValue() {
                return new BigDecimal("50.00");
            }

            @Override
            public String getTransactionType() {
                return "CREDIT";
            }
        };
        return List.of(summary);
    }
}
