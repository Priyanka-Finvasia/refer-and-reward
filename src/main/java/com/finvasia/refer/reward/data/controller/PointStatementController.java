package com.finvasia.refer.reward.data.controller;

import com.finvasia.common.controller.GenericController;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.PointTransaction;
import com.finvasia.refer.reward.data.dto.StatementData;
import com.finvasia.refer.reward.data.dto.StatementResponse;
import com.finvasia.refer.reward.data.service.PointStatementService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(Constants.ReferAndRewardDataServiceApi.API_PREFIX)
@Validated
public class PointStatementController extends GenericController {

    private final PointStatementService pointStatementService;


    public PointStatementController(PointStatementService pointStatementService) {
        this.pointStatementService = pointStatementService;
    }

    @GetMapping(Constants.ProcessStatement.API_PROCESS_STATEMENT)
    public ResponseEntity<ResponseBO<StatementResponse>> getStatement(HttpServletRequest httpServletRequest) {
        StatementResponse statementData = pointStatementService.getStatementByDate(httpServletRequest);
        return sendResponse(statementData, Constants.ResponseMessageConstants.RESPONSE_SUCCESS, httpServletRequest);
    }
}
