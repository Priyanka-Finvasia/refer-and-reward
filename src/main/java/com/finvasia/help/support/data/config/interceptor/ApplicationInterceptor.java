package com.finvasia.help.support.data.config.interceptor;

import com.finvasia.help.support.data.config.PropertiesConfig;
import com.finvasia.help.support.data.dto.UserProfile;
import org.slf4j.MDC;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.finvasia.common.enums.ErrorMessageCodeEnum;
import com.finvasia.common.exceptions.UnauthorizedException;
import com.finvasia.nbauth.model.UserData;
import com.finvasia.nbauth.util.HeaderValidationUtility;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class ApplicationInterceptor implements HandlerInterceptor {

	private PropertiesConfig propertiesConfig;

	private UserProfile userProfile;

	private HeaderValidationUtility headerValidationUtility;

	public ApplicationInterceptor(PropertiesConfig propertiesConfig, UserProfile userProfile,
			HeaderValidationUtility headerValidationUtility) {
		super();
		this.propertiesConfig = propertiesConfig;
		this.userProfile = userProfile;
		this.headerValidationUtility = headerValidationUtility;

	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws Exception {

		UserData userData = headerValidationUtility.commonValidation(propertiesConfig.getHashDigestSecretKey(),
				propertiesConfig.getAuthTokenSecretKey(), request, propertiesConfig.getUserAuthDynamoTableName(),
				propertiesConfig.getFvTimestampBuffer(), propertiesConfig.getUserAllowedStatuses(),
				propertiesConfig.isUserStageCheckBypassEnable());

		if (userData == null) {
			response.setStatus(HttpStatus.UNAUTHORIZED.value());
			throw new UnauthorizedException(ErrorMessageCodeEnum.USER_NOT_FOUND_IN_DB);
		}

		request.setAttribute(com.finvasia.common.constants.Constants.ApiHeaders.USER_DATA, userData);
		BeanUtils.copyProperties(userData, userProfile);
		MDC.put(com.finvasia.common.constants.Constants.CommonConstants.MDC_USER_ID,
				String.valueOf(userData.getNbUserId()));

		BeanUtils.copyProperties(userData, userProfile);

		return true;

	}

}