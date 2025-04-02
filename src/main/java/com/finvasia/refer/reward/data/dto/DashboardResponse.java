package com.finvasia.refer.reward.data.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class DashboardResponse {
     private String boost;
     private String cashback;
     private List<ReferRewoardDashBoardResponse> referRewoardList;
}
