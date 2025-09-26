package com.finvasia.refer.reward.data.util;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.model.UserData;
import com.finvasia.nbauth.service.AuthS3Service;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.service.ReferAndRewardDataService;
import com.google.gson.Gson;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ProcessCustomerService {
    private final ReferAndRewardRepository referAndRewardRepository;
    private final ReferAndRewardDataService referAndRewardDataService;
    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final SecureRandom random = new SecureRandom();
    private final LoggerUtils loggerUtils;
    private final AuthS3Service authS3Service;
    private final PropertiesConfig propertiesConfig;
    private final Gson gson;

    public boolean checkAndProcessNewCustomerForReferAndReward(String mobileNumber) {

        Optional<ReferAndReward> referAndRewardOptional = referAndRewardRepository.findByEventTypeAndMobileNumber(Constants.StringConstants.CUSTOMER_REGISTER, mobileNumber);

        if (referAndRewardOptional.isEmpty()) {
            String userS3data = authS3Service.readDataFromS3(propertiesConfig.getAuthDataFileS3BasePath().replace(com.finvasia.nbauth.constants.Constants.StringConstants.MOBILE_NUMBER_FIELD_CONSTANT, mobileNumber));
            if (StringUtils.hasText(userS3data)) {

                UserData userData = gson.fromJson(userS3data, UserData.class);
                CustomerReferAndRewardRequest customerReferAndRewardRequest = new CustomerReferAndRewardRequest();

                customerReferAndRewardRequest.setMobileNumber(mobileNumber);
                customerReferAndRewardRequest.setEventType(Constants.StringConstants.CUSTOMER_REGISTER);
                customerReferAndRewardRequest.setRequestId(generateRandomString());
                customerReferAndRewardRequest.setCustomerName(userData.getUserFullName());

                boolean isNewCustomer = referAndRewardDataService.processCustomerRequest(customerReferAndRewardRequest);
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "Process to create customer Request with MobilNumber : {}", mobileNumber);

                return isNewCustomer;
            }
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "User Name Not Found in S3 file");
            return false;
        }
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "customer already register with Refer and reward by mobile number : {}", mobileNumber);
        return true;
    }

    public static String generateRandomString() {
        return random.ints(12, 0, CHARACTERS.length()).mapToObj(value -> String.valueOf(CHARACTERS.charAt(value))).collect(Collectors.joining());
    }

}