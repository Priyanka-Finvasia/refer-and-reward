package com.finvasia.refer.reward.data.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
public class CoinBurnRequest {

    @NotNull(message = "amount is mandatory")
    @Pattern(
        regexp = "^(\\d{1,18})(\\.\\d{1,2})?$",
        message = "amount must be a decimal number with up to 18 digits before the decimal and up to 2 decimal places"
    )
    private String amount;

}