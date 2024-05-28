package com.finvasia.help.support.data.util;

import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.help.support.data.constants.Constants.RegexpPattern;
import com.finvasia.help.support.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class Validator {

    public void validateCategoryId(String categoryId) {
        if (Objects.isNull(categoryId) || categoryId.isEmpty()) {
            throw new ValidationException(
                ReferAndRewardDataServiceErrorMessageCodeEnum.CATEGORY_NUMERIC_VALUE_ALLOWED);
        } else if (!categoryId.matches(RegexpPattern.NUMERIC_ONLY)) {
            throw new ValidationException(
                ReferAndRewardDataServiceErrorMessageCodeEnum.CATEGORY_NUMERIC_VALUE_ALLOWED);
        }
    }

    public void validateQuery(String query) {
        if (Objects.isNull(query) || query.isEmpty()) {
            throw new ValidationException(
                ReferAndRewardDataServiceErrorMessageCodeEnum.QUERY_NUMERIC_VALUE_ALLOWED);
        } else if (query.length() < 2) {
            throw new ValidationException(
                ReferAndRewardDataServiceErrorMessageCodeEnum.QUERY_NUMERIC_VALUE_ALLOWED);
        }
    }
}