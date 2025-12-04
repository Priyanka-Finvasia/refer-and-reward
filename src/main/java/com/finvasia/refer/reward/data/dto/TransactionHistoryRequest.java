package com.finvasia.refer.reward.data.dto;

import lombok.Data;

@Data
public class TransactionHistoryRequest {
    private String startDate;

    private String endDate;

    private String pageNumber;

    private String pageSize;
}
