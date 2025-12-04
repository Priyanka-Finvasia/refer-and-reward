package com.finvasia.refer.reward.data.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SsoAuthTokenResponse {

    private String accessToken;
    private String expiresIn;
    private String programId;
    private String ssoToken;
    private String ssoUrl;

}
