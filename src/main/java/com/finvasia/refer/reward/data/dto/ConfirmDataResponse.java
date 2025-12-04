package com.finvasia.refer.reward.data.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfirmDataResponse {

    private String epayId;
    private String epayTxnId;
    private String paidByPoints;
}
