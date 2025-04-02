package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class RewardListRequest {
    @Min(0)
    @JsonProperty("page_number")
    private int pageNumber = 0;
    @Min(10)
    @JsonProperty("page_size")
    private int pageSize = 10;
}
