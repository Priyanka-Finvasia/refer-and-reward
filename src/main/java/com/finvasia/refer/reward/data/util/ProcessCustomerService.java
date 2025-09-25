package com.finvasia.refer.reward.data.util;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.UserRepository;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.service.ReferAndRewardDataService;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class ProcessCustomerService {
    private final ReferAndRewardRepository referAndRewardRepository;
    private final UserRepository userRepository;
    private final ReferAndRewardDataService referAndRewardDataService;
    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final SecureRandom random = new SecureRandom();
    private final LoggerUtils loggerUtils;

    public ProcessCustomerService(ReferAndRewardRepository referAndRewardRepository, UserRepository userRepository,
            ReferAndRewardDataService referAndRewardDataService, LoggerUtils loggerUtils) {
        this.referAndRewardRepository = referAndRewardRepository;
        this.userRepository = userRepository;
        this.referAndRewardDataService = referAndRewardDataService;
        this.loggerUtils = loggerUtils;
    }

    public boolean checkAndProcessNewCustomerForReferAndReward(String mobileNumber) {

        Optional<ReferAndReward> referAndRewardOptional = referAndRewardRepository.findByEventTypeAndMobileNumber(Constants.StringConstants.ONBOARDING, mobileNumber);

        if (referAndRewardOptional.isEmpty() || (referAndRewardOptional.get().getTransactionDetailList().get(0).isEligibleForRetry())) {
            Optional<String> userOptional = userRepository.findCustomerNameByMobileNumber(mobileNumber);
            if (userOptional.isPresent()) {
                CustomerReferAndRewardRequest customerReferAndRewardRequest = new CustomerReferAndRewardRequest();
                customerReferAndRewardRequest.setMobileNumber(mobileNumber);
                customerReferAndRewardRequest.setEventType(Constants.StringConstants.CUSTOMER_REGISTER);
                customerReferAndRewardRequest.setRequestId(generateRandomString());
                customerReferAndRewardRequest.setCustomerName(userOptional.get());
                boolean isNewCustomer = referAndRewardDataService.processCustomerRequest(customerReferAndRewardRequest);
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "Process to create customer Request with MobilNumber : {}", mobileNumber);
                return isNewCustomer;
            }
            return false;
        }
        loggerUtils.printLogStatement(LogLevelEnum.INFO, "customer already register with Refer and reward by mobile number : {}", mobileNumber);
        return true;
    }

    public static String generateRandomString() {
        return random.ints(12, 0, CHARACTERS.length()).mapToObj(value -> String.valueOf(CHARACTERS.charAt(value))).collect(Collectors.joining());
    }

}