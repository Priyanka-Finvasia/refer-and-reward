package com.finvasia.refer.reward.data.config.interceptor;

import com.finvasia.common.constants.Constants;
import com.finvasia.common.exceptions.UnauthorizedException;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class InternalCommunicationApiInterceptor implements HandlerInterceptor {

    private final PropertiesConfig propertiesConfig;

    public InternalCommunicationApiInterceptor(PropertiesConfig propertiesConfig) {
        super();
        this.propertiesConfig = propertiesConfig;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        String apiKey = request.getHeader(Constants.ApiHeaders.API_KEY);
        String apiSecret = request.getHeader(Constants.ApiHeaders.API_SECRET);

        if (StringUtils.hasText(apiKey) && StringUtils.hasText(apiSecret)
                && propertiesConfig.getInternalApiKey().equals(apiKey) && propertiesConfig.getInternalApiSecret()
                .equals(apiSecret)) {

            MDC.put(com.finvasia.common.constants.Constants.CommonConstants.MDC_USER_ID,
                    String.valueOf(request.getHeader(Constants.ApiHeaders.USER_ID)));

            return true;
        } else {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            throw new UnauthorizedException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.UNAUTHORIZED_USER);
        }

    }

    @Override
    public void afterCompletion(
            HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex)
            throws Exception {
        MDC.remove(com.finvasia.common.constants.Constants.CommonConstants.MDC_USER_ID);
    }

}
