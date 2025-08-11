package com.finvasia.refer.reward.data.config.interceptor;

import com.finvasia.common.enums.SpringProfileEnum;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.constants.Constants.AuthenticationServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.DashBoardServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.EarnAndBurnServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.ReferAndRewardDataServiceApi;
import com.finvasia.refer.reward.data.constants.Constants.RewardEligibilityApi;
import com.finvasia.refer.reward.data.constants.Constants.TransactionHistoryApi;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class WebConfiguration implements WebMvcConfigurer {

    private final PropertiesConfig propertiesConfig;

    private final CommonInterceptor commonInterceptor;
    private final InternalCommunicationApiInterceptor internalCommunicationApiInterceptor;
    private final ApplicationInterceptor applicationInterceptor;
    private final RefereeOnboardingInterceptor refereeOnboardingInterceptor;


    public WebConfiguration(CommonInterceptor commonInterceptor, PropertiesConfig propertiesConfig,
                            InternalCommunicationApiInterceptor internalCommunicationApiInterceptor,
                            ApplicationInterceptor applicationInterceptor, RefereeOnboardingInterceptor refereeOnboardingInterceptor) {

        super();
        this.commonInterceptor = commonInterceptor;
        this.propertiesConfig = propertiesConfig;
        this.internalCommunicationApiInterceptor = internalCommunicationApiInterceptor;
        this.applicationInterceptor = applicationInterceptor;
        this.refereeOnboardingInterceptor = refereeOnboardingInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {

        registry.addInterceptor(commonInterceptor).order(0)
                .excludePathPatterns(getSwaggerApiPaths(new ArrayList<>()));

        registry.addInterceptor(internalCommunicationApiInterceptor)
                .addPathPatterns(getInternalApiIncludedApiList())
                .excludePathPatterns(
                        AuthenticationServiceApi.API_PREFIX + AuthenticationServiceApi.GET_AUTH_TOKEN)
                .order(1);

        registry.addInterceptor(applicationInterceptor)
                .addPathPatterns(getApplicationIncludedApiPaths())
                .excludePathPatterns(getApplicationExcludedApiPaths()).order(2);

        registry.addInterceptor(refereeOnboardingInterceptor)
                .addPathPatterns(List.of(Constants.ReferralRewardApi.API_PREFIX + Constants.ReferralRewardApi.APPLY_REFERRAL_CODE_V1_API)).order(3);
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

    private List<String> getInternalApiIncludedApiList() {
        List<String> apiPaths = new ArrayList<>();
        apiPaths.add(AuthenticationServiceApi.API_PREFIX
                + Constants.ReferAndRewardDataServiceApi.API_PROCESS_CUSTOMER);
        apiPaths.add(AuthenticationServiceApi.API_PREFIX
                + Constants.ReferAndRewardDataServiceApi.API_PROCESS_TRANSACTION);
        apiPaths.add(AuthenticationServiceApi.API_PREFIX
                + Constants.ReferAndRewardDataServiceApi.API_PROCESS_EVENT);
        apiPaths.add(AuthenticationServiceApi.API_PREFIX
                + ReferAndRewardDataServiceApi.SET_DOWN_TIME_FLAG);
        apiPaths.add(EarnAndBurnServiceApi.API_PREFIX + EarnAndBurnServiceApi.BALANCE_CHECK);
        apiPaths.add(EarnAndBurnServiceApi.API_PREFIX + EarnAndBurnServiceApi.BURN_COIN_INITIATE_ORDER);
        apiPaths.add(EarnAndBurnServiceApi.API_PREFIX + EarnAndBurnServiceApi.EARN_COIN);
        apiPaths.add(RewardEligibilityApi.API_PREFIX + RewardEligibilityApi.CHECK_REWARD_ELIGIBILITIES);
        return apiPaths;
    }

    private List<String> getApplicationIncludedApiPaths() {
        List<String> apiPaths = new ArrayList<>();
        apiPaths.add(AuthenticationServiceApi.API_PREFIX + AuthenticationServiceApi.GET_AUTH_TOKEN);
        apiPaths.add(DashBoardServiceApi.API_PREFIX + DashBoardServiceApi.REWARD_LIST);
        apiPaths.add(ReferAndRewardDataServiceApi.API_PREFIX + ReferAndRewardDataServiceApi.UNLOCK_REWARDS);
        apiPaths.add(TransactionHistoryApi.API_PREFIX + TransactionHistoryApi.GET_REWARD_TRANSACTION_HISTORY);
        apiPaths.add(Constants.ReferralRewardApi.API_PREFIX + Constants.ReferralRewardApi.GET_REFERRAL_CODE_V1_API);
        return apiPaths;
    }

    private List<String> getApplicationExcludedApiPaths() {
        List<String> apiPaths = new ArrayList<>(getSwaggerApiPaths(new ArrayList<>()));
        apiPaths.add(Constants.ReferAndRewardDataServiceApi.API_PREFIX + Constants.MockApiUrlMapping.API_MOCK
                + "/**");
        apiPaths.add(Constants.MockApiUrlMapping.API_PREFIX + Constants.MockApiUrlMapping.API_MOCK + "/**");
        return apiPaths;
    }

}