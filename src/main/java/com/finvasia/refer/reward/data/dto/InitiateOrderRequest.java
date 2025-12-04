package com.finvasia.refer.reward.data.dto;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor

public class InitiateOrderRequest {

    private String requestId;
    private String programCode;
    @SerializedName("customerIdentificationMethod")
    private String customerIdentificationMethod;
    @SerializedName("customerUniqueIdentifier")
    private String customerUniqueIdentifier;
    private Double invoiceAmt;
    private String orderNo;
}
