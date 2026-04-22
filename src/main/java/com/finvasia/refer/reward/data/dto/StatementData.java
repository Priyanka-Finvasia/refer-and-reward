package com.finvasia.refer.reward.data.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class StatementData {
    private Long timestamp;
    private String description;
    private String type;
    private Integer points;
    private String orderId;
    private String transactionDate;
}
