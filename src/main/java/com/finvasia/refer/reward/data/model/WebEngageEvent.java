package com.finvasia.refer.reward.data.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebEngageEvent {

    private String criteria;
    private String mobileNumber;
    private String eventName;
    private String rewardType;
    private String currency;
    private BigDecimal rewardAmount;
    private Date expiryDate;
    private Date createdOn;
}
