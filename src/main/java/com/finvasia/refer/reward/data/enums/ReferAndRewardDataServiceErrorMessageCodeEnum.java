package com.finvasia.refer.reward.data.enums;

import com.finvasia.common.enums.ErrorMessageCodeEnumInterface;

/* @formatter:off */
public enum ReferAndRewardDataServiceErrorMessageCodeEnum implements ErrorMessageCodeEnumInterface {

    JSON_PARSING_EXCEPTION("JSON Parsing exception", 90150006),
    INTERNAL_SERVICE_ERROR("Internal service is currently down, please try after some time",
        90150007),
    NO_DATA_FOUND("No Data Found", 90150008),
    ALREADY_PROCESSED_CUSTOMER("Customer Register is already completed", 90150008),
    ALREADY_PROCESSED_TRANSACTION("Transaction process is already completed", 90150008),
    ALREADY_PROCESSED_EVENT("Event process is already completed", 90150008),
    UNAUTHORIZED_USER("Unauthorized User", 90150009),

    REFER_API_INVALID_RESPONSE(
        "Refer and Reward api response not as expected", 90080018),

    SOMETHING_WENT_WRONG("Something went wrong, please try again later",
        90080019),

    HMAC_EXCEPTION_SIGNATURE("Unexpected error occurred while generating HMAC signature", 90080020),
    NO_REWARD_FOUND("You have not earned any rewards yet.", 90080021),
    REFER_REWARD_ID_NUMERIC("refer-rewards-id must be numeric", 90080022),
    REFERRAL_CODE_GENERATION_FAILED("We're having trouble creating your referral code right now. Please try again later.",90080023);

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