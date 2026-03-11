package com.finvasia.refer.reward.data.dto;

import lombok.Builder;
import lombok.Data;

import java.util.Collections;
import java.util.List;

@Builder
@Data
public class DashboardResponse {
    private long totalCount;
    private DashboardSummary summary;
    private List<ReferRewardDashboardResponse> referRewoardList;

    public DashboardResponse() {
        this(0, null, Collections.emptyList());
    }

    public DashboardResponse(long totalCount,
                             DashboardSummary summary,
                             List<ReferRewardDashboardResponse> referRewoardList) {
        this.totalCount = totalCount;
        this.summary = summary;
        this.referRewoardList = referRewoardList;
    }
}
