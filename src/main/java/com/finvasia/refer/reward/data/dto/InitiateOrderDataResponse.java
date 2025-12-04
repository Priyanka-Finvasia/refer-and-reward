package com.finvasia.refer.reward.data.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InitiateOrderDataResponse {
    private String epayId;
    private String epayLoad;
    private String isPointOnly;
    private String payByPoints;
    private String refadd1;
    private String refadd2;
    private String refadd3;

}