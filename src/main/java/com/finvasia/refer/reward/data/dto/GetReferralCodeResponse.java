package com.finvasia.refer.reward.data.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GetReferralCodeResponse {

    private String referralCode;

    private String referralMessage;
    
}
