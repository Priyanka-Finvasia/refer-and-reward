package com.finvasia.refer.reward.data.exception;

import com.finvasia.common.dto.ErrorBO;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.common.enums.ErrorMessageCodeEnum;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.handler.GenericExceptionHandler;
import jakarta.servlet.http.HttpServletRequest;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class ReferAndRewardDataServiceGenericExceptionHandler extends GenericExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ResponseBO<Object>> handleMethodArgumentNotValidException(
        MethodArgumentNotValidException exception, HttpServletRequest request) {

        loggerUtils.printExceptionLogStatement(LogLevelEnum.ERROR, "MethodArgumentNotValidException : {}", exception);
        Set<String> seenFields = new HashSet<>();
        List<ErrorBO> errors = exception.getBindingResult().getFieldErrors().stream()
            .filter(fieldError -> seenFields.add(fieldError.getField()))
            .map(fieldError -> {
                ErrorBO errorBO =  new ErrorBO();
                errorBO.setErrorMessage(fieldError.getDefaultMessage());
                errorBO.setErrorCode(ErrorMessageCodeEnum.INVALID_REQUEST_BODY_PARAMETER.getCode());
                return errorBO;
            })
            .toList();
        return genericController.sendFailure(null, errors, HttpStatus.BAD_REQUEST.value(), request);
    }

    @ExceptionHandler(NumberFormatException.class)
    public
    ResponseEntity  <ResponseBO<Object>> handleIllegalArgumentException(NumberFormatException exception, HttpServletRequest request) {
        loggerUtils.printExceptionLogStatement(LogLevelEnum.ERROR, "MethodArgumentNotValidException : {}", exception);
        List<ErrorBO> errors = List.of(new ErrorBO(ErrorMessageCodeEnum.INVALID_REQUEST_BODY.getMessage(), ErrorMessageCodeEnum.INVALID_REQUEST_BODY.getCode()));
        return genericController.sendFailure(null, errors, HttpStatus.BAD_REQUEST.value(), request);
    }

}