package com.finvasia.refer.reward.data.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ActivationPayload {
    private String apiUrl;
    private PointActivationRequest request;
}
