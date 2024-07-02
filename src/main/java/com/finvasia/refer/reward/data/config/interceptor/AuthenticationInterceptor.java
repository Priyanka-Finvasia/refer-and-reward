package com.finvasia.refer.reward.data.config.interceptor;

import com.finvasia.nbauth.model.UserData;
import com.finvasia.nbauth.util.HeaderValidationUtility;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.model.UserProfile;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Enumeration;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

@Component
@Slf4j
public class AuthenticationInterceptor implements HandlerInterceptor {

    private PropertiesConfig propertiesConfig;
    private UserProfile userProfile;
    private HeaderValidationUtility headerValidationUtility;

    @Autowired
    public AuthenticationInterceptor(PropertiesConfig propertiesConfig, UserProfile userProfile,
        HeaderValidationUtility headerValidationUtility) {
        this.propertiesConfig = propertiesConfig;
        this.userProfile = userProfile;
        this.headerValidationUtility = headerValidationUtility;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
        Object handler)
        throws Exception {
        log.info("[preHandle]" + "[" + request.getMethod() + "]" + request.getRequestURI()
            + getParameters(request));

        /*UserData userData = headerValidationUtility.commonValidation(
            propertiesConfig.getHashDigestSecretKey(),
            propertiesConfig.getAuthTokenSecretKey(), request,
            propertiesConfig.getUserAuthDynamoTableName(),
            propertiesConfig.getFvTimestampBuffer(), propertiesConfig.getUserAllowedStatuses(),
            propertiesConfig.isUserStageCheckBypassEnable());*/

        UserData userData = new UserData();
        userData.setMobileNumber("9478833696");
        userData.setStatus("A");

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
        log.info("[postHandle][" + request + "]");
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
            if (ipAddr != null && !ipAddr.equals("")) {
                builder.append("&_psip=" + ipAddr);
            }
            return builder.toString();
        }
        return "";
    }

    private String getRemoteAddr(HttpServletRequest request) {
        String ipFromHeader = request.getHeader("X-FORWARDED-FOR");
        if (ipFromHeader != null && ipFromHeader.length() > 0) {
            log.debug("ip from proxy - X-FORWARDED-FOR : " + ipFromHeader);
            return ipFromHeader;
        }
        return request.getRemoteAddr();
    }
}
