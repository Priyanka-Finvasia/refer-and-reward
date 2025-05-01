package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.finvasia.refer.reward.data.constants.Constants.StringConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class TransactionHistoryRequest {
    @JsonProperty("start_date")
    @NotBlank(message = "start_date is required")
    @Pattern(regexp = StringConstants.DATE_FORMATTER_PATTERN,message = "start_date must be in format yyyy-MM-dd HH:mm:ss"
    )
    private String startDate;

    @JsonProperty("end_date")
    @NotBlank(message = "end_date is required")
    @Pattern(regexp =  StringConstants.DATE_FORMATTER_PATTERN,  message = "end_date must be in format yyyy-MM-dd HH:mm:ss"
    )
    private String endDate;

    @JsonProperty("page_number")
    @NotBlank(message = "page_number is required")
    private String pageNumber;

    @JsonProperty("page_size")
    @NotBlank(message = "page_size is required")
    private String pageSize;
}
