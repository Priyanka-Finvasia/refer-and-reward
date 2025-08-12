package com.finvasia.refer.reward.data.service;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.exceptions.ExpectationFailedException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.nbdb.entity.UserReferralDetails;
import com.finvasia.nbdb.repository.UserReferralRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.GetReferralCodeResponse;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;


@Service
public class ReferralRewardService {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final UserProfile userProfile;
    private final RandomNumberUtility randomNumberUtility;
    private final RewardEligibilityService rewardEligibilityService;

    private final UserReferralRepository userReferralRepository;

    private static final int MAX_RETRIES = 5;

    public ReferralRewardService(LoggerUtils loggerUtils,
            PropertiesConfig propertiesConfig,
            UserProfile userProfile,
            RandomNumberUtility randomNumberUtility,
            UserReferralRepository userReferralRepository,
            RewardEligibilityService rewardEligibilityService) {
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.userProfile = userProfile;
        this.randomNumberUtility = randomNumberUtility;
        this.userReferralRepository = userReferralRepository;
        this.rewardEligibilityService = rewardEligibilityService;
    }

    public GetReferralCodeResponse getReferralCode() {

        long referrerUserId = userProfile.getNbUserId();

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "ReferralRewardService :: getting referral code for user with id {} ", referrerUserId);

        String uniqueReferralCode = generateUniqueReferralCode();

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "ReferralRewardService :: uniqueReferralCode :: {}", uniqueReferralCode);

        LocalDateTime referralCodeCreatedAt = LocalDateTime.now();

        LocalDateTime referralCodeExpiry = referralCodeCreatedAt.plusDays(propertiesConfig.getReferralCodeExpiresInDays());

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "ReferralRewardService :: uniqueReferralCode :: {}, token expires at :: {}", uniqueReferralCode, referralCodeExpiry);

        UserReferralDetails userReferralDetailsRecord = UserReferralDetails.builder()
                .referrerUserId(referrerUserId)
                .referrerMobileNumber(userProfile.getMobileNumber())
                .referralCode(uniqueReferralCode)
                .createdAt(referralCodeCreatedAt)
                .referralCodeExpiry(referralCodeExpiry)
                .build();
        try {
            userReferralRepository.save(userReferralDetailsRecord);
        } catch (Exception exception) {

            loggerUtils.printExceptionLogStatement(LogLevelEnum.ERROR, "Exception encountered while saving referral code in db", exception);
            throw new ExpectationFailedException(ReferAndRewardDataServiceErrorMessageCodeEnum.REFERRAL_CODE_GENERATION_FAILED);
        }

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "ReferralRewardService :: saved referralCode to db successfully :: {}", userReferralDetailsRecord);

        String referralMessageTemplate = Constants.StringConstants.DEFAULT_REFERRAL_MESSAGE;

        if (!CollectionUtils.isEmpty(rewardEligibilityService.getReferAndRewardData())
                && StringUtils.hasText((String) rewardEligibilityService.getReferAndRewardData().get(Constants.StringConstants.REFERRAL_MESSAGE_KEY))) {

            referralMessageTemplate = (String) rewardEligibilityService.getReferAndRewardData().get(Constants.StringConstants.REFERRAL_MESSAGE_KEY);

        }

        String referralMessage = referralMessageTemplate.replace(Constants.StringConstants.REFERRAL_CODE_PLACEHOLDER, uniqueReferralCode);

        return new GetReferralCodeResponse(uniqueReferralCode, referralMessage);

    }

    private String generateUniqueReferralCode() {

        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            String referralCode = randomNumberUtility.generateReferralCode(propertiesConfig.getReferralCodeLength());

            loggerUtils.printLogStatement(LogLevelEnum.INFO, "referralCode generated :: {}, attempt :: {}", referralCode, attempt);

            if (!userReferralRepository.existsByReferralCode(referralCode)) {
                return referralCode;
            }
        }

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Referral code generation failed after 5 retries. Possible code space exhaustion or high collision rate.");

        throw new ExpectationFailedException(ReferAndRewardDataServiceErrorMessageCodeEnum.REFERRAL_CODE_GENERATION_FAILED);

    }


}
