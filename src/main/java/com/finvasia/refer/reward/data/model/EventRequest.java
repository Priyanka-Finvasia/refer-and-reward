package com.finvasia.refer.reward.data.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.finvasia.refer.reward.data.dto.CommonRequestParameter;
import com.google.gson.annotations.SerializedName;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class EventRequest extends CommonRequestParameter {

    @SerializedName("activityDate")
    private String activityDate;
    @SerializedName("activityId")
    private String activityId;
    @SerializedName("typeOfEvent")
    private String typeOfEvent;
    @SerializedName("subTypeOfActivity")
    private String subTypeOfActivity;

    public EventRequest(String requestId, String uniqueCustomerId, String activityDate, String activityId, String typeOfEvent, String subTypeOfActivity) {
        super(requestId, uniqueCustomerId);
        this.activityDate = activityDate;
        this.activityId = activityId;
        this.typeOfEvent = typeOfEvent;
        this.subTypeOfActivity = subTypeOfActivity;
    }
}
