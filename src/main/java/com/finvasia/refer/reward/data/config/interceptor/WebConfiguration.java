package com.finvasia.refer.reward.data.config.interceptor;

import com.finvasia.common.enums.SpringProfileEnum;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.constants.Constants.AuthenticationServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ReferAndRewardDataServiceApi;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfiguration implements WebMvcConfigurer {

    private CommonInterceptor commonInterceptor;
    private ApplicationInterceptor applicationInterceptor;
    private PropertiesConfig propertiesConfig;
    private AuthenticationInterceptor authenticationInterceptor;

    public WebConfiguration(CommonInterceptor commonInterceptor, PropertiesConfig propertiesConfig,
        ApplicationInterceptor applicationInterceptor,
        AuthenticationInterceptor authenticationInterceptor) {

        super();
        this.commonInterceptor = commonInterceptor;
        this.propertiesConfig = propertiesConfig;
        this.applicationInterceptor = applicationInterceptor;
        this.authenticationInterceptor = authenticationInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(commonInterceptor).order(0)
            .excludePathPatterns(getSwaggerApiPaths(new ArrayList<>()));
        registry.addInterceptor(applicationInterceptor)
            .addPathPatterns(AuthenticationServiceApi.API_PREFIX
                    + ReferAndRewardDataServiceApi.API_PROCESS_CUSTOMER,
                AuthenticationServiceApi.API_PREFIX
                    + ReferAndRewardDataServiceApi.API_PROCESS_TRANSACTION,
                AuthenticationServiceApi.API_PREFIX
                    + ReferAndRewardDataServiceApi.API_PROCESS_EVENT)
            .excludePathPatterns(
                AuthenticationServiceApi.API_PREFIX + AuthenticationServiceApi.GET_AUTH_TOKEN)
            .order(1);
        registry.addInterceptor(authenticationInterceptor)
            .addPathPatterns(
                AuthenticationServiceApi.API_PREFIX + AuthenticationServiceApi.GET_AUTH_TOKEN)
            .excludePathPatterns(getApplicationExcludedApiPaths()).order(2);
    }

    private List<String> getSwaggerApiPaths(List<String> apiPaths) {

        if (SpringProfileEnum.QA.getProfile().equals(propertiesConfig.getSpringActiveProfile())
            || SpringProfileEnum.DEV.getProfile().equals(propertiesConfig.getSpringActiveProfile())
            || SpringProfileEnum.LOCAL.getProfile()
            .equals(propertiesConfig.getSpringActiveProfile())) {

            apiPaths.add("/actuator/**");
            apiPaths.add("/v3/api-docs");
            apiPaths.add("/v3/api-docs/**");
            apiPaths.add("/swagger-ui.html");
            apiPaths.add("/swagger-ui/**");
        }

        apiPaths.add("/error");

        return apiPaths;
    }

    private List<String> getApplicationExcludedApiPaths() {
        List<String> apiPaths = new ArrayList<>(getSwaggerApiPaths(new ArrayList<>()));
        apiPaths.add(
            Constants.ReferAndRewardDataServiceApi.API_PREFIX + Constants.MockApiUrlMapping.API_MOCK
                + "/**");
        apiPaths.add(
            Constants.MockApiUrlMapping.API_PREFIX + Constants.MockApiUrlMapping.API_MOCK + "/**");
        return apiPaths;
    }

}