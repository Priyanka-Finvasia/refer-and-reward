package com.finvasia.refer.reward.data.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.finvasia.refer.reward.data.dto.CommonRequestParameter;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class EventRequest extends CommonRequestParameter {

    private String activityDate;

    private String activityId;

    private String typeOfEvent;

    private String subTypeOfActivity;

    public EventRequest(String requestId, String uniqueCustomerId, String activityDate, String activityId, String typeOfEvent, String subTypeOfActivity,String range) {
        super(requestId, uniqueCustomerId,range);
        this.activityDate = activityDate;
        this.activityId = activityId;
        this.typeOfEvent = typeOfEvent;
        this.subTypeOfActivity = subTypeOfActivity;
    }
}
