package com.finvasia.refer.reward.data.mockObjects;

import com.finvasia.refer.reward.data.dto.StatementResponse;
import com.finvasia.refer.reward.data.dto.TransactionHistoryRequest;
import com.finvasia.refer.reward.data.dto.TransactionHistoryResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TransactionHistoryMockResponse {

    public TransactionHistoryResponse transactionHistoryResponse(){
        StatementResponse mockStatement = new StatementResponse();
        mockStatement.setTimestamp(System.currentTimeMillis());
        mockStatement.setDescription("Order reward points credited");
        mockStatement.setType("CREDIT");
        mockStatement.setPoints(100);
        mockStatement.setOrderId("ORD123456789");
        mockStatement.setTransactionDate("2025-05-01T10:15:30Z");
        TransactionHistoryResponse transactionHistoryResponse = new TransactionHistoryResponse();
        List<StatementResponse> mockStatements = List.of(mockStatement);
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
        return "{\"Data\":{\"access_token\":\"testAccessToken\"}}";
    }

    public TransactionHistoryRequest getTransactionRequest() {
        TransactionHistoryRequest request = new TransactionHistoryRequest();
        request.setPageNumber("0");
        request.setPageSize("10");
        return request;
    }
}
