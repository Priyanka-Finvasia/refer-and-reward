package com.finvasia.refer.reward.data.util;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.enums.OnboardingRewardEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.UserRepository;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.service.ReferAndRewardDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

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
    private final UserRepository userRepository;

    public boolean checkAndProcessNewCustomerForReferAndReward(String mobileNumber) {

        Optional<ReferAndReward> referAndRewardOptional = referAndRewardRepository.isCustomerAlreadyRegister(mobileNumber);
        // Only process if shouldProcessCustomer returns false
        if (shouldProcessCustomer(referAndRewardOptional)) {
            Optional<String> customerNameOptional = userRepository.findCustomerNameByMobileNumber(mobileNumber);

            if (customerNameOptional.isPresent()) {
                
                CustomerReferAndRewardRequest request = buildCustomerRequest(mobileNumber, customerNameOptional.get());
                boolean isNewCustomer = referAndRewardDataService.processCustomerRequest(request);

                loggerUtils.printLogStatement(LogLevelEnum.INFO, "Processed customer request for MobileNumber: {}", mobileNumber);
                return isNewCustomer;
            }

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "User Name not found in S3 for MobileNumber: {}", mobileNumber);
            return false;
        }

        loggerUtils.printLogStatement(LogLevelEnum.INFO,
                "Customer already registered in Refer and Reward for MobileNumber: {}", mobileNumber);
        return true;
    }


    private boolean shouldProcessCustomer(Optional<ReferAndReward> referAndRewardOptional) {
        if (referAndRewardOptional.isEmpty()) return true;

        ReferAndReward reward = referAndRewardOptional.get();

        return (reward.getEventType().equalsIgnoreCase(OnboardingRewardEnum.ONBOARDING.getValue())
                && reward.getRequestType().equalsIgnoreCase(Constants.StringConstants.CUSTOMER_REGISTER))
                ? false : true;
    }


    private CustomerReferAndRewardRequest buildCustomerRequest(String mobileNumber, String customerName) {
        CustomerReferAndRewardRequest request = new CustomerReferAndRewardRequest();
        request.setMobileNumber(mobileNumber);
        request.setEventType(Constants.StringConstants.CUSTOMER_REGISTER);
        request.setRequestId(generateRandomString());
        request.setCustomerName(customerName);
        return request;
    }

    public static String generateRandomString() {
        return random.ints(12, 0, CHARACTERS.length())
                .mapToObj(i -> String.valueOf(CHARACTERS.charAt(i)))
                .collect(Collectors.joining());
    }
}