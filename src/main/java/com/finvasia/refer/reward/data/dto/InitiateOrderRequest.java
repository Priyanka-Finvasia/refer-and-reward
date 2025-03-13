package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InitiateOrderRequest {

    @JsonProperty("request_id")
    private String requestId;
    @JsonProperty("program_code")
    private String programCode;
    @SerializedName("customerIdentificationMethod")
    private String customerIdentificationMethod;
    @SerializedName("customerUniqueIdentifier")
    private String customerUniqueIdentifier;
    @JsonProperty("invoice_amt")
    private double invoiceAmt;
    @JsonProperty("order_no")
    private String orderNo;
}
