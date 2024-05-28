package com.finvasia.help.support.data.enums;

import com.finvasia.common.enums.ErrorMessageCodeEnumInterface;

/* @formatter:off */
public enum ReferAndRewardDataServiceErrorMessageCodeEnum implements ErrorMessageCodeEnumInterface {

    JSON_PARSING_EXCEPTION("JSON Parsing exception", 90150006),
    CATEGORY_NUMERIC_VALUE_ALLOWED("category must be numeric and cannot be blank",90150009),
    QUERY_NUMERIC_VALUE_ALLOWED("Query value must be greater than 2 characters anf cannot be blank",90150009),
    UNAUTHORIZED_USER("Unauthorized User", 90150009);
    private final String message;
    private final int code;

    private ReferAndRewardDataServiceErrorMessageCodeEnum(String message, int code) {
        this.message = message;
        this.code = code;
    }

    @Override
    public String getMessage() {
        return message;
    }

    @Override
    public int getCode() {
        return code;
    }

}