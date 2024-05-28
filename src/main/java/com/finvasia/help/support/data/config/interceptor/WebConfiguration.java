package com.finvasia.help.support.data.config.interceptor;

import com.finvasia.help.support.data.config.PropertiesConfig;
import com.finvasia.help.support.data.constants.Constants;
import com.finvasia.help.support.data.constants.Constants.RefreshApi;
import java.util.ArrayList;
import java.util.List;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.finvasia.common.enums.SpringProfileEnum;

@Configuration
public class WebConfiguration implements WebMvcConfigurer {

	private CommonInterceptor commonInterceptor;
	private ApplicationInterceptor applicationInterceptor;
	private PropertiesConfig propertiesConfig;

	private RefreshDataInterceptor refreshDataInterceptor;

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
			//.excludePathPatterns(getApplicationExcludedApiPaths()).addPathPatterns(RefreshApi.API_PREFIX + RefreshApi.REFRESH).order(2);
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
		List<String> apiPaths = new ArrayList<>();
		apiPaths.addAll(getSwaggerApiPaths(apiPaths));
		apiPaths.add(Constants.MockApiUrlMapping.API_PREFIX + Constants.MockApiUrlMapping.API_MOCK + "/**");
		return apiPaths;
	}

}