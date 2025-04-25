package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.finvasia.refer.reward.data.constants.Constants.RegexpPattern;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(Include.NON_NULL)
public class RewardListRequest {
    @NotBlank(message = StringConstants.PAGE_NUMBER_VALIDATION)
    @Pattern(regexp = RegexpPattern.NUMERIC_REGEX_PATTER,message = StringConstants.PAGE_NUMBER_VALIDATION)
    @JsonProperty("page_number")
    private String pageNumber;

    @NotBlank(message = StringConstants.PAGE_SIZE_VALIDATION)
    @Min(value = 10, message = StringConstants.PAGE_SIZE_VALIDATION)
    @JsonProperty("page_size")
    private String pageSize;
}
