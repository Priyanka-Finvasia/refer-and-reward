package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.refer.reward.data.dto.RewardHistoryResponse;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import com.finvasia.refer.reward.data.dto.TransactionHistoryResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TransactionHistoryMockResponse {

    public TransactionHistoryResponse transactionHistoryResponse(){
        RewardHistoryResponse mockStatement = new RewardHistoryResponse();
        mockStatement.setTimestamp(System.currentTimeMillis());
        mockStatement.setDescription("Order reward points credited");
        mockStatement.setType("CREDIT");
        mockStatement.setPoints(100);
        mockStatement.setOrderId("ORD123456789");
        mockStatement.setTransactionDate("2025-05-01T10:15:30Z");
        TransactionHistoryResponse transactionHistoryResponse = new TransactionHistoryResponse();
        List<RewardHistoryResponse> mockStatements = List.of(mockStatement);
        transactionHistoryResponse.setStatementResponses(mockStatements);
        return transactionHistoryResponse;
    }
    public TransactionHistoryRequest transactionHistoryRequest(){
        TransactionHistoryRequest request = new TransactionHistoryRequest();
        request.setStartDate("2023-03-10");
        request.setEndDate("2023-03-16");
        request.setPageNumber("0");
        request.setPageSize("10");
        return request;
    }

    public String getDecryptedResponse() {
        return "{\"success\":true,\"statementResponses\":[{\"timestamp\":1678886400000,\"description\":\"Test Transaction\",\"amount\":100.0}]}";
    }

    public Map getSsoResponseMap() {
        Map<String, Object> ssoResponseMap = new HashMap<>();
        Map<String, Object> dataMap = new HashMap<>();
        dataMap.put("access_token", "testAccessToken");
        ssoResponseMap.put("Data", dataMap);
        return ssoResponseMap;
    }

    public String getMockAccessTokenJsonString() {
        return "{\"Code\":200,\"Message\":\"\",\"Success\":true,\"Data\":{\"access_token\":\"eyJ0eXAiOiJKV1QiLCJhbGciOiJSUzI1NiIsIng1dCI6ImpZekR2VlgwZ2FDblpkTHV0SV9BU0dlbnJXUSIsImtpZCI6ImpZekR2VlgwZ2FDblpkTHV0SV9BU0dlbnJXUSJ9.eyJpc3MiOiJodHRwczovL3VhdGF1dGhiOS5sb3lsdHkuY29tL2lkZW50aXR5IiwiYXVkIjoiaHR0cHM6Ly91YXRhdXRoYjkubG95bHR5LmNvbS9pZGVudGl0eS9yZXNvdXJjZXMiLCJleHAiOjE3NDcxMzQyMzEsIm5iZiI6MTc0NzEzMDYzMSwiY2xpZW50X2lkIjoiM2RhZDY4YmQtMDYyYi0xMWVmLTljZDMtMDA1MDU2OTgyNGRmZ3Vlc3QiLCJjbGllbnRfUHJvZ3JhbUlkIjoiNzc1ZGQ5ZjgtMDA4YS00Y2U5LTg3NzQtYzcwNWI1Y2MyNmRlIiwiY2xpZW50X0d1ZXN0VXNlciI6IlRydWUiLCJzY29wZSI6WyJyZWFkIiwid3JpdGUiXX0.r49Ys-fr_SKd0N5ctgQeh5z9LAfZ47U4FJuOPGb-OLLCnwvtZzvyGgdWfUyoaFXpioWzo5PHbCGMdpVJMlnzJ18HvGwYFu1syKsSzs0HzX_SfE8sw8KLNzusrk9sikEaMMV1VuJFmG-L8RuxDMjPyaIkceLr7-2GKz-I100iCQc4rsdnpZl1zr5bSkYUrj7bR3Pp34OALh9lVbVyOTzy-RRyAKpNB_QAUC_EAdXtmv4FnU_ahDt2FymgFzVpEvW2BdrN4t7Od8fJ1yTS5GouYimEclnjBEB-BcVOOtxplyBRh2GQ_pXPdWAjX7FdOkjJeNxq5pJfFrodibjfQ8SExA\",\"expires_in\":\"3600\"},\"FailureReasons\":[]}";
    }

    public TransactionHistoryRequest getTransactionRequest() {
        TransactionHistoryRequest request = new TransactionHistoryRequest();
        request.setPageNumber("0");
        request.setPageSize("10");
        return request;
    }
}
