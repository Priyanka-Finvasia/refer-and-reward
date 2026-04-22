package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PointTransaction {
    private Long timestamp;
    private String description;
    private String type;
    private Double points;
    private String transactionType;
    private Double transactionAmount;
    private Long postDate;
    private String denomination;
    private String merchantName;
    private String transactionId;
    private Object attributes;
    private String orderId;
}
