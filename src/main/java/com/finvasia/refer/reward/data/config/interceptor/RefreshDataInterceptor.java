package com.finvasia.refer.reward.data.config.interceptor;


import com.finvasia.common.constants.Constants.ApiHeaders;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.UnauthorizedException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class RefreshDataInterceptor implements HandlerInterceptor {

    private final PropertiesConfig propertiesConfig;

    private final LoggerUtils loggerUtils;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
            Object handler) throws Exception {

        HttpSession httpSession = request.getSession();
        String sessionId = httpSession.getId();
        request.setAttribute("session-id", sessionId);

        MDC.put(com.finvasia.common.constants.Constants.CommonConstants.MDC_SESSION_ID, sessionId);
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Request started : {}", sessionId);

        return validateHeadersForAPI(request, response);

    }

    private boolean validateHeadersForAPI(HttpServletRequest request,
            HttpServletResponse response) {

        String internalApiKey = request.getHeader(ApiHeaders.API_KEY);
        String internalApiSecret = request.getHeader(ApiHeaders.API_SECRET);

        if (StringUtils.hasText(internalApiKey) && StringUtils.hasText(internalApiSecret)
                && propertiesConfig.getInternalApiKey()
                .equals(internalApiKey) && propertiesConfig.getInternalApiSecret()
                .equals(internalApiSecret)) {

            return true;
        } else {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            throw new UnauthorizedException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.UNAUTHORIZED_USER);
        }
    }

}