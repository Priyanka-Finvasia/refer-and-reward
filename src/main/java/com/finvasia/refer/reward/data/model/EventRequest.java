package com.finvasia.refer.reward.data.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.finvasia.refer.reward.data.dto.CommonRequestParameter;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class EventRequest extends CommonRequestParameter {

    private String activityDate;

    private String activityId;

    private String typeOfEvent;

    private String subTypeOfActivity;

}
