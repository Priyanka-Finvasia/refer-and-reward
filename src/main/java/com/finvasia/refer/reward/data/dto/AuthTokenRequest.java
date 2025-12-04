package com.finvasia.refer.reward.data.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthTokenRequest {

    private String grantType;
    private String clientId;
    private String clientSecret;
    private String scope;

}
