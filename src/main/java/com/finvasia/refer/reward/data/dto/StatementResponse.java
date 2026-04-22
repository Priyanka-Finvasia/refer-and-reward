package com.finvasia.refer.reward.data.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class StatementResponse {
    private List<StatementData> boastList;
    private List<String> failureReasons;

}
