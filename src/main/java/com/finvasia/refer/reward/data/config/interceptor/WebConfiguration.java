package com.finvasia.refer.reward.data.config.interceptor;

import com.finvasia.common.enums.SpringProfileEnum;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.constants.Constants.RefreshApi;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class WebConfiguration implements WebMvcConfigurer {

    private final CommonInterceptor commonInterceptor;
    private final ApplicationInterceptor applicationInterceptor;
    private final PropertiesConfig propertiesConfig;
    private final RefreshDataInterceptor refreshDataInterceptor;

    public WebConfiguration(CommonInterceptor commonInterceptor, PropertiesConfig propertiesConfig,
                            ApplicationInterceptor applicationInterceptor,
                            RefreshDataInterceptor refreshDataInterceptor) {
        super();
        this.commonInterceptor = commonInterceptor;
        this.propertiesConfig = propertiesConfig;
        this.applicationInterceptor = applicationInterceptor;
        this.refreshDataInterceptor = refreshDataInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(commonInterceptor).order(0).excludePathPatterns(getSwaggerApiPaths(new ArrayList<>()));
        registry.addInterceptor(applicationInterceptor).excludePathPatterns(RefreshApi.API_PREFIX + RefreshApi.REFRESH).order(1);
        registry.addInterceptor(refreshDataInterceptor).excludePathPatterns(getApplicationExcludedApiPaths()).order(2);
    }

    private List<String> getSwaggerApiPaths(List<String> apiPaths) {

        if (SpringProfileEnum.QA.getProfile().equals(propertiesConfig.getSpringActiveProfile())
                || SpringProfileEnum.DEV.getProfile().equals(propertiesConfig.getSpringActiveProfile())
                || SpringProfileEnum.LOCAL.getProfile().equals(propertiesConfig.getSpringActiveProfile())) {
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
        apiPaths.add(Constants.MockApiUrlMapping.API_PREFIX + Constants.MockApiUrlMapping.API_MOCK + "/**");
        return apiPaths;
    }

}