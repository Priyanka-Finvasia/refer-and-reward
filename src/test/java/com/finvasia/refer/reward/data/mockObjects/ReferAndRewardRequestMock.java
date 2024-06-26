package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.refer.reward.data.dto.AuthTokenRequest;
import com.finvasia.refer.reward.data.dto.AuthTokenResponse;
import com.finvasia.refer.reward.data.dto.CustomerEventRequest;
import com.finvasia.refer.reward.data.dto.CustomerProfileRequest;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.dto.CustomerTransactionRequest;

public class ReferAndRewardRequestMock {

    public CustomerReferAndRewardRequest getCustomerReferAndRewardRequest() {
        CustomerReferAndRewardRequest customerReferAndRewardRequest = new CustomerReferAndRewardRequest();
        customerReferAndRewardRequest.setCustomerName("Dummy");
        customerReferAndRewardRequest.setMobileNumber("98765*****");
        customerReferAndRewardRequest.setEventType("Onboarding");
        return customerReferAndRewardRequest;
    }

    public CustomerProfileRequest getCustomerProfileRequest() {
        CustomerProfileRequest customerProfileRequest = new CustomerProfileRequest();
        customerProfileRequest.setCustomerName("Dummy");
        customerProfileRequest.setMobileNumber("98765*****");
        customerProfileRequest.setUniqueCustomerId("98765*****");
        customerProfileRequest.setRequestId("3ea3238616987186");
        return customerProfileRequest;
    }

    public CustomerTransactionRequest getCustomerTransactionRequest() {
        CustomerTransactionRequest customerTransactionRequest = new CustomerTransactionRequest();
        customerTransactionRequest.setMobileNumber("98765*****");
        customerTransactionRequest.setTransactionType("BBPS_Payment");
        customerTransactionRequest.setTransactionSubType("Bill_Payment");
        customerTransactionRequest.setTransactionId("BBPS");
        customerTransactionRequest.setTransactionId("nkh****");
        customerTransactionRequest.setEventType("BBPS");
        return customerTransactionRequest;
    }

    public CustomerEventRequest getCustomerEventRequest() {
        CustomerEventRequest customerEventRequest = new CustomerEventRequest();
        customerEventRequest.setMobileNumber("98765*****");
        customerEventRequest.setEventType("SA_Aggregator");
        customerEventRequest.setAccountNumber("1234****");
        customerEventRequest.setActivityId("23423****");
        customerEventRequest.setFipId("131***");
        return customerEventRequest;
    }

    public AuthTokenRequest getAuthTokenRequest() {
        return AuthTokenRequest.builder()
            .clientId("123***")
            .clientSecret("123***")
            .grantType("123***").scope("123***").build();
    }

    public AuthTokenResponse getAuthTokenReponse() {
        return AuthTokenResponse.builder()
            .tokenType("bearer")
            .expiresIn("1400")
            .accessToken("rKkf518NxaJAVQQbuIsKglpZo0B0N6v").build();
    }

}
