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
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import java.util.Enumeration;

@Component
public class ApplicationInterceptor1 implements HandlerInterceptor {

    private final PropertiesConfig propertiesConfig;
    private final LoggerUtils loggerUtils;

    public ApplicationInterceptor1(PropertiesConfig propertiesConfig, LoggerUtils loggerUtils) {
        this.propertiesConfig = propertiesConfig;
        this.loggerUtils = loggerUtils;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {

        loggerUtils.printLogStatement(
                LogLevelEnum.INFO, "[preHandle][" + request + "]" + "[" + request.getMethod() + "]"
                        + request.getRequestURI() + getParameters(request));

        HttpSession httpSession = request.getSession();
        String sessionId = httpSession.getId();
        request.setAttribute("session-id", sessionId);

        MDC.put(com.finvasia.common.constants.Constants.CommonConstants.MDC_SESSION_ID, sessionId);
        loggerUtils.printLogStatement(
                LogLevelEnum.INFO, "Request started : {}", sessionId);

        return validateHeadersForAPI(request, response);

    }

    private boolean validateHeadersForAPI(HttpServletRequest request,
                                          HttpServletResponse response) {

        String apiKey = request.getHeader(ApiHeaders.API_KEY);
        String apiSecret = request.getHeader(ApiHeaders.API_SECRET);

        if (StringUtils.hasText(apiKey) && StringUtils.hasText(apiSecret)
                && propertiesConfig.getApiKey().equals(apiKey) && propertiesConfig.getApiSecret()
                .equals(apiSecret)) {

            MDC.put(com.finvasia.common.constants.Constants.CommonConstants.MDC_USER_ID,
                    String.valueOf(request.getHeader(ApiHeaders.USER_ID)));

            return true;
        } else {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            throw new UnauthorizedException(
                    ReferAndRewardDataServiceErrorMessageCodeEnum.UNAUTHORIZED_USER);
        }
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
                           ModelAndView modelAndView) {
        loggerUtils.printLogStatement(
                LogLevelEnum.INFO, "[postHandle][" + request + "]");
    }

    private String getParameters(HttpServletRequest request) {
        StringBuilder builder = new StringBuilder();
        Enumeration<?> e = request.getParameterNames();
        if (e != null) {
            builder.append("?");
            while (e.hasMoreElements()) {
                if (builder.length() > 1) {
                    builder.append("&");
                }
                String curr = (String) e.nextElement();
                builder.append(curr + "=");
                if (curr.contains("password") || curr.contains("pass") || curr.contains("pwd")) {
                    builder.append("*****");
                } else {
                    builder.append(request.getParameter(curr));
                }
            }
            String ipAddr = getRemoteAddr(request);
            if (ipAddr != null && !ipAddr.isEmpty()) {
                builder.append("&_psip=" + ipAddr);
            }
            return builder.toString();
        }
        return "";
    }

    private String getRemoteAddr(HttpServletRequest request) {
        String ipFromHeader = request.getHeader("X-FORWARDED-FOR");
        if (ipFromHeader != null && !ipFromHeader.isEmpty()) {
            loggerUtils.printLogStatement(
                    LogLevelEnum.DEBUG, "ip from proxy - X-FORWARDED-FOR : " + ipFromHeader);
            return ipFromHeader;
        }
        return request.getRemoteAddr();
    }
}