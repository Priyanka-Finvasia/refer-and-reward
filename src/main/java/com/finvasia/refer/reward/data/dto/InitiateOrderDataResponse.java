package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InitiateOrderDataResponse {
    @JsonProperty("epay_id")
    private String epayId;
    @JsonProperty("epay_load")
    private String epayLoad;
    @JsonProperty("is_point_only")
    private String isPointOnly;
    @JsonProperty("pay_by_points")
    private String payByPoints;
    private String refadd1;
    private String refadd2;
    private String refadd3;

}
