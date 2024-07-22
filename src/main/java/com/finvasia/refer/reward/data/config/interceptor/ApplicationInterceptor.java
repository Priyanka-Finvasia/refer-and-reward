package com.finvasia.refer.reward.data.config.interceptor;

import com.finvasia.nbauth.model.UserData;
import com.finvasia.nbauth.util.HeaderValidationUtility;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.model.UserProfile;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

@Component
@Slf4j
public class ApplicationInterceptor implements HandlerInterceptor {

    private final PropertiesConfig propertiesConfig;
    private final UserProfile userProfile;
    private final HeaderValidationUtility headerValidationUtility;

    public ApplicationInterceptor(PropertiesConfig propertiesConfig, UserProfile userProfile,
                                  HeaderValidationUtility headerValidationUtility) {
        this.propertiesConfig = propertiesConfig;
        this.userProfile = userProfile;
        this.headerValidationUtility = headerValidationUtility;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {

        UserData userData = headerValidationUtility.commonValidation(
                propertiesConfig.getHashDigestSecretKey(),
                propertiesConfig.getAuthTokenSecretKey(), request,
                propertiesConfig.getUserAuthDynamoTableName(),
                propertiesConfig.getFvTimestampBuffer(), propertiesConfig.getUserAllowedStatuses(),
                propertiesConfig.isUserStageCheckBypassEnable());

        if (userData != null) {
            BeanUtils.copyProperties(userData, userProfile);
            MDC.put(com.finvasia.common.constants.Constants.CommonConstants.MDC_USER_ID,
                    String.valueOf(userData.getNbUserId()));
            return true;
        }

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        return false;

    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
                           ModelAndView modelAndView) {
        MDC.remove(com.finvasia.common.constants.Constants.CommonConstants.MDC_USER_ID);
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex)
            throws Exception {
        MDC.remove(com.finvasia.common.constants.Constants.CommonConstants.MDC_USER_ID);
    }

}
