package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.common.model.UserData;

public class MockUserData {

    public UserData getMockUserData(Long userId, String mobileNumber) {
        return UserData.builder()
                .nbUserId(userId)
                .mobileNumber(mobileNumber).build();
    }

}
