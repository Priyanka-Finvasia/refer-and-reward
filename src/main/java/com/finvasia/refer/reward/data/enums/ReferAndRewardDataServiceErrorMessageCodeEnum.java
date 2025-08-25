package com.finvasia.refer.reward.data.enums;

import com.finvasia.common.enums.ErrorMessageCodeEnumInterface;

/* @formatter:off */
public enum ReferAndRewardDataServiceErrorMessageCodeEnum implements ErrorMessageCodeEnumInterface {

    JSON_PARSING_EXCEPTION(90170001),
    INTERNAL_SERVICE_ERROR(90170002),
    NO_DATA_FOUND(90170003),
    ALREADY_PROCESSED_CUSTOMER(90170004),
    ALREADY_PROCESSED_TRANSACTION(90170005),
    ALREADY_PROCESSED_EVENT(90150006),
    UNAUTHORIZED_USER(90170007),

    REFER_API_INVALID_RESPONSE(90170008),

    SOMETHING_WENT_WRONG(90170009),

    HMAC_EXCEPTION_SIGNATURE(90170010),
    NO_REWARD_FOUND(90170011),
    REFER_REWARD_ID_NUMERIC(90170012),
    REFERRAL_CODE_GENERATION_FAILED(90170013),
    INVALID_REFERRAL_CODE(90170014),
    REFERRAL_CODE_ALREADY_APPLIED_BY_REFEREE(90170015),
    REFERRAL_CODE_ALREADY_USED(90170016),
    REFERRAL_CODE_EXPIRED(90170017);

    private final int code;

    private ReferAndRewardDataServiceErrorMessageCodeEnum( int code) {
        this.code = code;
    }

    @Override
    public int getCode() {
        return code;
    }

}