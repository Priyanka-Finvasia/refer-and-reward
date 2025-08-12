package com.finvasia.refer.reward.data.config.interceptor;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.HttpUtils;
import com.finvasia.common.utils.InterceptorUtils;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.constants.Constants.DashBoardServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ReferAndRewardDataServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.RewardEligibilityApi;
import com.finvasia.refer.reward.data.constants.Constants.TransactionHistoryApi;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Component
public class CommonInterceptor implements HandlerInterceptor {

    private final PropertiesConfig propertiesConfig;
    private final LoggerUtils loggerUtils;

    public CommonInterceptor(PropertiesConfig propertiesConfig, LoggerUtils loggerUtils) {
        super();
        this.propertiesConfig = propertiesConfig;
        this.loggerUtils = loggerUtils;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
            Object handler)
            throws Exception {

        HttpSession httpSession = request.getSession();
        String sessionId = httpSession.getId();
        request.setAttribute(
                com.finvasia.common.constants.Constants.ApiHeaders.SESSION_ID_FIELD_NAME, sessionId);

        MDC.put(com.finvasia.common.constants.Constants.CommonConstants.MDC_SESSION_ID, sessionId);

        /* Adding ip as user id untill user id is saved in MDC */
        MDC.put(com.finvasia.common.constants.Constants.CommonConstants.MDC_USER_ID, HttpUtils.getRemoteAddr(request));
        MDC.put(com.finvasia.common.constants.Constants.CommonConstants.MDC_REQUEST_ID, UUID.randomUUID().toString());
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Request started : {}", sessionId);

        checkIfApiExistsOrNot(request);

        return true;
    }

    private void checkIfApiExistsOrNot(HttpServletRequest request) {

        String requestURI = request.getRequestURI();
        requestURI = requestURI.replace(
                propertiesConfig.getContextPath() + ReferAndRewardDataServiceApi.API_PREFIX, "");

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Request Uri : {}", requestURI);

        List<Field> fields = new ArrayList<>();
        fields.addAll(Arrays.asList(Constants.ReferAndRewardDataServiceApi.class.getFields()));
        fields.addAll(Arrays.asList(Constants.AuthenticationServiceApi.class.getFields()));
        fields.addAll(Arrays.asList(Constants.EarnAndBurnServiceApi.class.getFields()));
        fields.addAll(Arrays.asList(DashBoardServiceApi.class.getFields()));
        fields.addAll(Arrays.asList(RewardEligibilityApi.class.getFields()));
        fields.addAll(Arrays.asList(TransactionHistoryApi.class.getFields()));
        fields.addAll(Arrays.asList(Constants.ReferralRewardApi.class.getFields()));
        InterceptorUtils.validateField(fields, requestURI);
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
            ModelAndView modelAndView) {
        MDC.remove(com.finvasia.common.constants.Constants.CommonConstants.MDC_USER_ID);
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex)
            throws Exception {
        MDC.clear();
    }

}