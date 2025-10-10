package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ValidationException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.UserRepository;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.CustomerReferAndRewardRequest;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import io.jsonwebtoken.lang.Collections;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ProcessCustomerService {
    private final ReferAndRewardRepository referAndRewardRepository;
    private final ReferAndRewardDataService referAndRewardDataService;
    private final LoggerUtils loggerUtils;
    private final UserRepository userRepository;
    private final RandomNumberUtility randomNumberUtility;

    public void checkAndProcessNewCustomerForReferAndReward(String mobileNumber, List<String> eventTypeList) {

        List<ReferAndReward> referAndRewardOptional = referAndRewardRepository.findByMobileNumberAndEventTypeIn(mobileNumber, eventTypeList);
        
        if (Collections.isEmpty(referAndRewardOptional)) {
            Optional<String> customerNameOptional = userRepository.findCustomerNameByMobileNumber(mobileNumber);

            if (customerNameOptional.isPresent()) {

                CustomerReferAndRewardRequest customerReferAndRewardRequest = buildCustomerRequest(mobileNumber, customerNameOptional.get());
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "[ReferAndReward] Processed customer request: {}", customerReferAndRewardRequest);

                referAndRewardDataService.processCustomerRequest(customerReferAndRewardRequest);
            } else {
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "ReferAndReward lookup failed — no user data found for mobileNumber={}", mobileNumber);

                throw new ValidationException("User Data Not Found By MobileNumber");
            }
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Refer and Reward registration skipped — user already registered [mobileNumber={}]", mobileNumber);

        }
    }

    private CustomerReferAndRewardRequest buildCustomerRequest(String mobileNumber, String customerName) {
        CustomerReferAndRewardRequest request = new CustomerReferAndRewardRequest();
        request.setMobileNumber(mobileNumber);
        request.setEventType(Constants.StringConstants.CUSTOMER_REGISTER);
        request.setRequestId(randomNumberUtility.getRandomNumberGenerate());
        request.setCustomerName(customerName);
        return request;
    }


}