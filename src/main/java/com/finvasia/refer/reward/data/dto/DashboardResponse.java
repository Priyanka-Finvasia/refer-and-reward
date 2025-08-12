package com.finvasia.refer.reward.data.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class DashboardResponse {
    private long totalCount;
    private DashboardSummary summary;
    private List<ReferRewardDashboardResponse> referRewoardList;
}
