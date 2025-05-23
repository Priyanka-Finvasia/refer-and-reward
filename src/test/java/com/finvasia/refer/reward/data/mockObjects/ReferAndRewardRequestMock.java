package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.refer.reward.data.dto.AuthTokenRequest;
import com.finvasia.refer.reward.data.dto.AuthTokenResponse;
import com.finvasia.refer.reward.data.dto.CustomerEventRequest;
import com.finvasia.refer.reward.data.dto.CustomerProfileRequest;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.dto.CustomerTransactionRequest;
import com.finvasia.refer.reward.data.dto.TransactionRequest;
import com.finvasia.refer.reward.data.model.EventRequest;
import java.util.Date;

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
        customerTransactionRequest.setTransactionId("324hqs***");
        customerTransactionRequest.setEventType("BBPS");
        customerTransactionRequest.setTransactionAmount(100);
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

    public EventRequest getEventrequest(){
        EventRequest  eventRequest= new EventRequest();
        eventRequest.setTypeOfEvent("SA_Aggregator");
        eventRequest.setUniqueCustomerId("98765*****");
        eventRequest.setActivityId("23423****");
        eventRequest.setRequestId("3ea3238616987186");
        eventRequest.setSubTypeOfActivity("SA");
        return eventRequest;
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

    public TransactionRequest getTransactionRequest() {
        TransactionRequest transactionRequest = new TransactionRequest();
        transactionRequest.setTransactionAmount(100);
        transactionRequest.setTransactionType("BBPS_Payment");
        transactionRequest.setUniqueCustomerId("98765*****");
        transactionRequest.setRequestId("3ea3238616987186");
        transactionRequest.setTransactionId("324hqs***");
        transactionRequest.setProduct("Bill_Payment");
        return transactionRequest;
    }

//    public ReferAndReward getMockEntity(){
//        return ReferAndReward.builder().id(Long.valueOf(1)).pointStatus("ACTIVE").expiryDate(new Date()).build();
//    }

}
