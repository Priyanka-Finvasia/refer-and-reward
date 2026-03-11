package com.finvasia.refer.reward.data.config.interceptor;

import com.finvasia.common.constants.Constants;
import com.finvasia.common.exceptions.UnauthorizedException;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class InternalCommunicationApiInterceptor implements HandlerInterceptor {

    private final PropertiesConfig propertiesConfig;

    @Override
    public boolean preHandle(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse,
            Object handler) {

        String apiKey = httpServletRequest.getHeader(Constants.ApiHeaders.API_KEY);
        String apiSecret = httpServletRequest.getHeader(Constants.ApiHeaders.API_SECRET);

        if (StringUtils.hasText(apiKey) && StringUtils.hasText(apiSecret)
                && propertiesConfig.getInternalApiKey().equals(apiKey) && propertiesConfig.getInternalApiSecret()
                .equals(apiSecret)) {

            MDC.put(com.finvasia.common.constants.Constants.CommonConstants.MDC_USER_ID,
                    String.valueOf(httpServletRequest.getHeader(Constants.ApiHeaders.USER_ID)));

            return true;
        } else {
            httpServletResponse.setStatus(HttpStatus.UNAUTHORIZED.value());
            throw new UnauthorizedException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.UNAUTHORIZED_USER);
        }

    }

}
