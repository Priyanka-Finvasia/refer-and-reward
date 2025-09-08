package com.finvasia.refer.reward.data.config.interceptor;

import com.finvasia.common.model.UserData;
import com.finvasia.nbauth.util.HeaderValidationUtility;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.model.UserProfile;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class ApplicationInterceptor implements HandlerInterceptor {

    private final PropertiesConfig propertiesConfig;
    private final UserProfile userProfile;
    private final HeaderValidationUtility headerValidationUtility;

    @Override
    public boolean preHandle(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse,
            Object handler) {

        UserData userData = headerValidationUtility.commonValidation(
                propertiesConfig.getHashDigestSecretKey(),
                propertiesConfig.getAuthTokenSecretKey(), httpServletRequest,
                propertiesConfig.getFvTimestampBuffer(),
                propertiesConfig.getUserAllowedStatuses(),
                propertiesConfig.isUserStageCheckBypassEnable()
        );

        if (userData != null) {
            BeanUtils.copyProperties(userData, userProfile);
            MDC.put(com.finvasia.common.constants.Constants.CommonConstants.MDC_USER_ID, String.valueOf(userData.getNbUserId()));
            return true;
        }

        httpServletResponse.setStatus(HttpStatus.UNAUTHORIZED.value());
        return false;
    }

}
