package com.finvasia.refer.reward.data.service;

import static com.finvasia.refer.reward.data.constants.Constants.StringConstants.REFERRAL_VALIDATED;

import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.enums.OnboardingRewardEnum;
import com.finvasia.common.enums.WebEngageEventsEnum;
import com.finvasia.common.exceptions.BadRequestException;
import com.finvasia.common.exceptions.ExpectationFailedException;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.model.UserData;
import com.finvasia.nbauth.service.AuthS3Service;
import com.finvasia.nbdb.entity.ReferAndReward;
import com.finvasia.nbdb.entity.RefereeDetails;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.nbdb.entity.UserReferralDetails;
import com.finvasia.nbdb.enums.RewardStatus;
import com.finvasia.nbdb.repository.ReferAndRewardRepository;
import com.finvasia.nbdb.repository.RefereeRepository;
import com.finvasia.nbdb.repository.RewardTransactionDetailRepository;
import com.finvasia.nbdb.repository.UserReferralRepository;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.constants.Constants;
import com.finvasia.refer.reward.data.dto.ApplyReferralCodeRequest;
import com.finvasia.refer.reward.data.dto.CustomerProfileRequest;
import com.finvasia.refer.reward.data.dto.GetReferralCodeResponse;
import com.finvasia.refer.reward.data.dto.StringMessageResponse;
import com.finvasia.refer.reward.data.enums.ReferAndRewardDataServiceErrorMessageCodeEnum;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.model.WebEngageEvent;
import com.finvasia.refer.reward.data.util.RandomNumberUtility;
import com.google.gson.Gson;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
public class ReferralRewardService {

    private final LoggerUtils loggerUtils;
    private final PropertiesConfig propertiesConfig;
    private final UserProfile userProfile;
    private final RandomNumberUtility randomNumberUtility;
    private final RewardEligibilityService rewardEligibilityService;
    private final AuthS3Service authS3Service;
    private final Gson gson;
    private final RewardAsyncService asyncService;

    private final UserReferralRepository userReferralRepository;
    private final RefereeRepository refereeRepository;
    private final ReferAndRewardRepository referAndRewardRepository;
    private final RewardTransactionDetailRepository rewardTransactionDetailRepository;

    private static final int MAX_RETRIES = 5;

    public ReferralRewardService(LoggerUtils loggerUtils,
            PropertiesConfig propertiesConfig,
            UserProfile userProfile,
            RandomNumberUtility randomNumberUtility,
            RewardEligibilityService rewardEligibilityService,
            AuthS3Service authS3Service,
            @Qualifier("gson") Gson gson,
            UserReferralRepository userReferralRepository,
            RefereeRepository refereeRepository,
            @Lazy RewardAsyncService asyncService,
            ReferAndRewardRepository referAndRewardRepository,
            RewardTransactionDetailRepository rewardTransactionDetailRepository) {
        this.loggerUtils = loggerUtils;
        this.propertiesConfig = propertiesConfig;
        this.userProfile = userProfile;
        this.randomNumberUtility = randomNumberUtility;
        this.rewardEligibilityService = rewardEligibilityService;
        this.authS3Service = authS3Service;
        this.gson = gson;
        this.userReferralRepository = userReferralRepository;
        this.refereeRepository = refereeRepository;
        this.referAndRewardRepository = referAndRewardRepository;
        this.rewardTransactionDetailRepository = rewardTransactionDetailRepository;
        this.asyncService = asyncService;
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

    public StringMessageResponse applyReferralCode(ApplyReferralCodeRequest referralCodeRequest) {

        long userId = userProfile.getNbUserId();

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "ReferralCodeRequest : referralCode :: {}, referee id :: {}", referralCodeRequest.getReferralCode(), userId);

        if (refereeRepository.existsByRefereeUserId(userId)) {
            throw new BadRequestException(ReferAndRewardDataServiceErrorMessageCodeEnum.REFERRAL_CODE_ALREADY_APPLIED_BY_REFEREE);
        }

        UserReferralDetails referralDetails = validateReferralCode(referralCodeRequest);

        RefereeDetails userRefereeDetails = RefereeDetails.builder()
                .refereeUserId(userId)
                .referral(referralDetails)
                .build();

        refereeRepository.save(userRefereeDetails);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "Referral code {} successfully validated and processed.", referralCodeRequest.getReferralCode());
        return new StringMessageResponse(REFERRAL_VALIDATED);
    }

    private UserReferralDetails validateReferralCode(ApplyReferralCodeRequest applyReferralCodeRequest) {

        UserReferralDetails userReferralDetails = userReferralRepository.findByReferralCode(applyReferralCodeRequest.getReferralCode()).orElseThrow(() -> new BadRequestException(ReferAndRewardDataServiceErrorMessageCodeEnum.INVALID_REFERRAL_CODE));

        loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "userReferralDetails : {}", userReferralDetails);

        if (userReferralDetails.getReferralCodeExpiry().isBefore(LocalDateTime.now())) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Referral code {} has expired at {}", applyReferralCodeRequest.getReferralCode(), userReferralDetails.getReferralCodeExpiry());
            throw new ExpectationFailedException(ReferAndRewardDataServiceErrorMessageCodeEnum.REFERRAL_CODE_EXPIRED);
        }

        if (userReferralDetails.isUsed()) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Referral code {} has already been used.", applyReferralCodeRequest.getReferralCode());
            throw new ExpectationFailedException(ReferAndRewardDataServiceErrorMessageCodeEnum.REFERRAL_CODE_ALREADY_USED);
        }

        return userReferralDetails;

    }

    @Transactional(readOnly = true)
    public RefereeDetails checkIfReferralApplicable(CustomerProfileRequest customerProfileRequest) {

        String customerMobileNumber = customerProfileRequest.getMobileNumber();

        String userS3data = authS3Service.readDataFromS3(propertiesConfig.getAuthDataFileS3BasePath().replace(com.finvasia.nbauth.constants.Constants.StringConstants.MOBILE_NUMBER_FIELD_CONSTANT, customerMobileNumber));

        if (StringUtils.hasText(userS3data)) {

            UserData userData = gson.fromJson(userS3data, UserData.class);
            if (userData != null) {

                Optional<RefereeDetails> refereeDetails = refereeRepository.findByRefereeUserIdWithParent(userData.getNbUserId());
                loggerUtils.printLogStatement(LogLevelEnum.INFO, "checkIfReferralApplicable :: refereeDetails.present() :: {}", refereeDetails.isPresent());

                if (refereeDetails.isEmpty()) return null;

                UserReferralDetails userReferralDetails = refereeDetails.get().getReferral();
                loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "checkIfReferralApplicable :: userReferralDetails :: {}", userReferralDetails);

                if (!userReferralDetails.isUsed()
                        && !userReferralDetails.getReferralCodeExpiry().isBefore(LocalDateTime.now())) {
                    customerProfileRequest.setReferrerCode(userReferralDetails.getReferrerMobileNumber());
                    return refereeDetails.get();
                } else {
                    loggerUtils.printLogStatement(LogLevelEnum.DEBUG, "checkIfReferralApplicable :: referralCode status :: ALREADY USED or EXPIRED :: {}", userReferralDetails.getReferralCode());

                    return null;
                }

            }

        }

        loggerUtils.printLogStatement(LogLevelEnum.ERROR, "User data not found for user : {}", customerMobileNumber);
        throw new ExpectationFailedException(ReferAndRewardDataServiceErrorMessageCodeEnum.SOMETHING_WENT_WRONG);
    }

    @Transactional
    public void markReferralCodeAsUsed(RefereeDetails refereeDetails) {

        UserReferralDetails userReferralDetails = refereeDetails.getReferral();

        RewardTransactionDetail rewardTransactionDetail = addReferralRewardEarnedToHistory(userReferralDetails.getReferrerMobileNumber());

        userReferralDetails.setUsed(true);
        userReferralDetails.setRefereeUserId(refereeDetails.getRefereeUserId());
        userReferralDetails.setRewardStatus(RewardStatus.ISSUED);
        userReferralDetails.setRewardIssuedAt(LocalDateTime.now());

        userReferralRepository.save(userReferralDetails);

        // send event to webEngage to inform referrer about rewards earned
        WebEngageEvent webEngageEvent = WebEngageEvent.builder()
                .criteria(Constants.TriggerCriteriaConstants.REFERRAL_POINTS_EARNED)
                .mobileNumber(userReferralDetails.getReferrerMobileNumber())
                .expiryDate(rewardTransactionDetail.getExpiryDate())
                .rewardAmount(rewardTransactionDetail.getCurrencyValue())
                .currency(rewardTransactionDetail.getCurrency())
                .eventName(WebEngageEventsEnum.REWARD_EARNED.toString())
                .rewardType(rewardTransactionDetail.getRewardType())
                .createdOn(rewardTransactionDetail.getCreatedOn())
                .build();

        asyncService.sendEventAndUserAttributeToWebEngage(webEngageEvent);
    }

    private RewardTransactionDetail addReferralRewardEarnedToHistory(String referrerMobileNumber) {

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "addReferralRewardEarnedToHistory :: {}", referrerMobileNumber);

        Date currentDate = new Date();

        Optional<ReferAndReward> referAndRewardOptional = referAndRewardRepository.findByEventTypeAndMobileNumber(OnboardingRewardEnum.REFERRAL_POINTS_EARNED_EVENT.getValue(), referrerMobileNumber);

        ReferAndReward referAndRewardRecord = referAndRewardOptional.orElseGet(() -> referAndRewardRepository.save(ReferAndReward.builder()
                .eventType(OnboardingRewardEnum.REFERRAL_POINTS_EARNED_EVENT.getValue())
                .mobileNumber(referrerMobileNumber)
                .build()));

        // insert a new record for referral point earned
        RewardTransactionDetail rewardTransactionDetail = RewardTransactionDetail.builder()
                .reward(referAndRewardRecord)
                .isUnlockRewardStatus(true)
                .isRedeemed(true)
                .rewardType(Constants.StringConstants.POINT)
                .pointStatus(Constants.StringConstants.ACTIVE_POINT_STATUS)
                .rewardMessageId(Constants.StringConstants.REFERRAL_MESSAGE_ID)
                .currency(OnboardingRewardEnum.REWARD_CURRENCY_INR.getValue())
                .currencyValue(BigDecimal.valueOf(propertiesConfig.getReferralPointsEarned())).denomination(BigDecimal.valueOf(propertiesConfig.getReferralPointsEarned()))
                .accrualDate(currentDate)
                .transactionType(OnboardingRewardEnum.REFERRAL_TRANSACTION_TYPE.getValue())
                .transactionSubType(OnboardingRewardEnum.REFERRAL_REWARD_EARNED_TRANSACTION_SUB_TYPE.getValue())
                .expiryDate(Date.from(currentDate.toInstant()
                                .atZone(ZoneId.systemDefault())
                                .plusYears(1)
                                .toInstant()))
                .build();

        rewardTransactionDetailRepository.save(rewardTransactionDetail);

        loggerUtils.printLogStatement(LogLevelEnum.INFO, "addReferralRewardEarnedToHistory :: {} with id {}", referrerMobileNumber, rewardTransactionDetail.getId());

        return rewardTransactionDetail;
    }

}
