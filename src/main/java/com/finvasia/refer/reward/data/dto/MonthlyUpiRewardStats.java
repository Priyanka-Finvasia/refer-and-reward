package com.finvasia.refer.reward.data.dto;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyUpiRewardStats {

    @SerializedName("firstP2PAndP2MTransaction")
    private Long firstP2PAndP2MTransaction;

    @SerializedName("seventMonthlyUpiTransaction")
    private Long seventMonthlyUpiTransaction;

    @SerializedName("upiPerMonthHighTransactionCriteria")
    private HighValueTransactionCriteria upiPerMonthHighTransactionCriteria;

    @SerializedName("threeP2PTransaction")
    private Long threeP2PTransaction;

    @SerializedName("twoP2PTransaction")
    private Long twoP2PTransaction;

    @SerializedName("threeP2MTransaction")
    private Long threeP2MTransaction;

    @SerializedName("twoP2MTransaction")
    private Long twoP2MTransaction;
}
