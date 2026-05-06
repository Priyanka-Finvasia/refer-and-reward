package com.finvasia.refer.reward.data.config;

import com.finvasia.common.utils.AwsSecretManagerUtil;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Configuration;

@Configuration
@Getter
@RefreshScope
public class PropertiesConfig {

    private final String internalApiKey;
    private final String internalApiSecret;
    private final AwsSecretManagerUtil awsSecretManagerUtil;
    private final int fvTimestampBuffer;
    private final String hashDigestSecretKey;
    private final String authTokenSecretKey;
    private final String contextPath;
    private final String springActiveProfile;
    private final String authDataFileS3BasePath;
    private final String userAllowedStatuses;
    private final String s3BucketName;
    private final String grantType;
    private final String clientId;
    private final String clientSecret;
    private final String scope;
    private final String referAndRewardAuthTokenApiUrl;
    private final String referAndRewardProcessCustomerApiUrl;
    private final String referAndRewardProcessTransactionApiUrl;
    private final String referAndRewardProcessEventApiUrl;
    private final boolean isUserStageCheckBypassEnable;
    private final String encryptionDecryptionSecretKey;
    private final String encryptionDecryptionSecretKeyIv;
    private final String dbUrl;
    private final String dbUsername;
    private final String dbPassword;
    private final int dbConnectionMaxPoolSize;
    private final int dbConnectionMinIdleSize;
    private final int dbConnectionIdleTimeout;
    private final int dbConnectionMaxLifetime;
    private final int dbConnectionTimeout;
    private final int dbConnectionLeakThreshold;
    private final int dbConnectionKeepaliveTime;
    private final String ssoAccessTokenApiUrl;
    private final String ssoTokenClientId;
    private final String ssoTokenClientSecret;
    private final String ssoTokenClientKey;
    private final String ssoResponseEncryptionKey;
    private final String ssoAuthTokenApiUrl;

    private final String burnApiClientId;
    private final String burnApiClientSecret;
    private final String burnApiClientKey;
    private final String burnApiEncryptionKey;
    private final String burnApiSubClientId;
    private final String burnCoinBalanceApiUrl;
    private final String burnCoinInitiateOrderApiUrl;
    private final String burnCoinConfirmOrderApiUrl;
    private final String burnCoinProgramCode;
    private final String burnCoinCustomerIdentificationMethod;
    private final String burnCoinOtp;
    private final String earnCoinReferAndRewardApiUrl;
    private final int rewardsExpiredMaxDay;
    private final String webEngageSqsUrl;
    private final int webEngageMaxRetryAttempts;
    public final String referAndRewardFileUrl;
    private final String statementApiUrl;
    private final String referAndRewardCustomerActivationApiUrl;
    private final String referAndRewardTransactionActivationApiUrl;
    private final String referAndRewardEventActivationApiUrl;

    private final int referralCodeLength;
    private final int referralCodeExpiresInDays;
    private final String refereeAllowedStatuses;

    private final int poolSize;
    private final int queueCapacity;
    private final int referralPointsEarned;
    private final List<String> eventTypeList;
    private final String rewardMessageFileUrl;
    private final String eligibilityRewardMessageFileUrl;
    private final String transactionHisotryMessageFileUrl;
    private final boolean isRangeParameterEnable;
    private final String upiRewardCampaignConfigUrl;
    private final String processTransactionRange;
    private final String digitalGoldTransactionApiUrl;
    private final Boolean isdigitalGoldInputTypeGrams;
    private final String digitalGoldRewardQueueUrl;
    private final String referAndRewardProcessTransactionApiUrlV2;

    public PropertiesConfig(AwsSecretManagerUtil awsSecretManagerUtil,
            @Value("${fv.timestamp.buffer.count}") int fvTimestampBuffer,
            @Value("${hash.digest.secret.key}") String hashDigestSecretKey,
            @Value("${auth.token.secret.key}") String authTokenSecretKey,
            @Value("${server.servlet.context-path}") String contextPath,
            @Value("${spring.profiles.active}") String springActiveProfile,
            @Value("${user.allowed.statuses}") String userAllowedStatuses,
            @Value("${internal.api.key}") String internalApiKey,
            @Value("${internal.api.secret}") String internalApiSecret,
            @Value("${s3.bucket.name}") String s3BucketName,
            @Value("${auth.data.file.s3.base.path}") String authDataFileS3BasePath,
            @Value("${grant.type}") String grantType,
            @Value("${client.id}") String clientId,
            @Value("${client.secret}") String clientSecret,
            @Value("${scope}") String scope,
            @Value("${db.url}") String dbUrl,
            @Value("${db.username}") String dbUsername,
            @Value("${db.password}") String dbPassword,
            @Value("${spring.datasource.hikari.maximum-pool-size}") int dbConnectionMaxPoolSize,
            @Value("${spring.datasource.hikari.minimum-idle}") int dbConnectionMinIdleSize,
            @Value("${spring.datasource.hikari.idle-timeout}") int dbConnectionIdleTimeout,
            @Value("${spring.datasource.hikari.max-lifetime}") int dbConnectionMaxLifetime,
            @Value("${spring.datasource.hikari.connection-timeout}") int dbConnectionTimeout,
            @Value("${spring.datasource.hikari.connection.leak.threshold}") int dbConnectionLeakThreshold,
            @Value("${spring.datasource.hikari.keepalive-time}") int dbConnectionKeepaliveTime,
            @Value("${refer.and.reward.auth.token.api.url}") String referAndRewardAuthTokenApiUrl,
            @Value("${refer.and.reward.process.customer.api.url}") String referAndRewardProcessCustomerApiUrl,
            @Value("${refer.and.reward.process.transaction.api.url}") String referAndRewardProcessTransactionApiUrl,
            @Value("${refer.and.reward.process.event.api.url}") String referAndRewardProcessEventApiUrl,
            @Value("${user.stage.check.bypass.enable}") boolean isUserStageCheckBypassEnable,
            @Value("${encryption.decryption.secret.key}") String encryptionDecryptionSecretKey,
            @Value("${encryption.decryption.secret.iv}") String encryptionDecryptionSecretKeyIv,
            @Value("${sso.access.token.api.url}") String ssoAccessTokenApiUrl,
            @Value("${sso.token.client.id}") String ssoTokenClientId,
            @Value("${sso.token.client.secret}") String ssoTokenClientSecret,
            @Value("${sso.token.client.key}") String ssoTokenClientKey,
            @Value("${sso.response.encryption.key}") String ssoResponseEncryptionKey,
            @Value("${sso.auth.token.api.url}") String ssoAuthTokenApiUrl,
            @Value("${burn.api.client.id}") String burnApiClientId,
            @Value("${burn.api.client.secret}") String burnApiClientSecret,
            @Value("${burn.api.client.key}") String burnApiClientKey,
            @Value("${burn.api.encryption.key}") String burnApiEncryptionKey,
            @Value("${burn.api.sub.client.id}") String burnApiSubClientId,
            @Value("${burn.coin.program.code}") String burnCoinProgramCode,
            @Value("${burn.coin.customer.identification.method}") String burnCoinCustomerIdentificationMethod,
            @Value("${burn.coin.otp}") String burnCoinOtp,
            @Value("${burn.coin.balance.api.url}") String burnCoinBalanceApiUrl,
            @Value("${burn.coin.initiate.order.api.url}") String burnCoinInitiateOrderApiUrl,
            @Value("${burn.coin.confirm.order.api.url}") String burnCoinConfirmOrderApiUrl,
            @Value("${earn.coin.refer.and.reward.api.url}") String earnCoinReferAndRewardApiUrl,
            @Value("${rewards.expired.max.day}") int rewardsExpiredMaxDay,
            @Value("${web.engage.sqs.url}") String webEngageSqsUrl,
            @Value("${web.engage.max.retry.attempts}") int webEngageMaxRetryAttempts,
            @Value("${refer.reward.file.url}") String referAndRewardFileUrl,
            @Value("${refer.reward.statement.api.url}") String statementApiUrl,
            @Value("${refer.and.reward.process.customer.activation.api.url}") String referAndRewardCustomerActivationApiUrl,
            @Value("${refer.and.reward.process.transaction.activation.api.url}") String referAndRewardTransactionActivationApiUrl,
            @Value("${refer.and.reward.process.event.activation.api.url}") String referAndRewardEventActivationApiUrl,
            @Value("${referral.code.length:8}") int referralCodeLength,
            @Value("${referral.code.expiry.in.days:14}") int referralCodeExpiresInDays,
            @Value("${referee.allowed.statuses}") String refereeAllowedStatuses,
            @Value("${async.request.poolsize}") int poolSize,
            @Value("${async.request.queuesize}") int queueCapacity,
            @Value("${referral.points.earned:100}") int referralPointsEarned,
            @Value("${customer.register.event.type}") List<String> eventTypeList,
            @Value("${refer.reward.message.file.url}") String rewardMessageFileUrl,
            @Value("${refer.reward.eligibility.message.file.url}") String eligibilityRewardMessageFileUrl,
            @Value("${refer.reward.transaction.history.message.file.url}") String transactionHistoryMessageFileUrl,
            @Value("${range.value.enable}") boolean isRangeAttributePass,
            @Value("${upi.reward.campaign.config.url}") String upiRewardCampaignConfigUrl,
            @Value("${process.transaction.range}") String processTransactionRange,
            @Value("${digital.gold.transaction.api.url}") String digitalGoldTransactionApiUrl,
            @Value("${is.digital.gold.input.type.grams}") Boolean isdigitalGoldInputTypeGrams,
            @Value("${digital.gold.reward.queue.url}") String digitalGoldRewardQueueUrl,
            @Value("${refer.and.reward.process.transaction.api.url.v2}") String referAndRewardProcessTransactionApiUrlV2
    ) {
        super();

        this.awsSecretManagerUtil = awsSecretManagerUtil;
        this.burnCoinProgramCode = burnCoinProgramCode;
        this.burnCoinCustomerIdentificationMethod = burnCoinCustomerIdentificationMethod;
        this.burnCoinBalanceApiUrl = burnCoinBalanceApiUrl;
        this.statementApiUrl = statementApiUrl;
        this.poolSize = poolSize;
        this.queueCapacity = queueCapacity;
        this.rewardMessageFileUrl = rewardMessageFileUrl;
        this.eligibilityRewardMessageFileUrl = eligibilityRewardMessageFileUrl;
        this.transactionHisotryMessageFileUrl = transactionHistoryMessageFileUrl;
        this.isRangeParameterEnable = isRangeAttributePass;


        /*
         * Call AwsSecretManagerUtil's getSecretsByEnvironment() to get the data from
         * SecretManager as Map
         */
        Map<String, String> propertiesMap = awsSecretManagerUtil.getSecretsByEnvironment(
                springActiveProfile);
        this.dbUrl = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, dbUrl);
        this.dbUsername = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap,
                dbUsername);
        this.dbPassword = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap,
                dbPassword);
        this.dbConnectionMaxPoolSize = dbConnectionMaxPoolSize;
        this.dbConnectionMinIdleSize = dbConnectionMinIdleSize;
        this.dbConnectionIdleTimeout = dbConnectionIdleTimeout;
        this.dbConnectionMaxLifetime = dbConnectionMaxLifetime;
        this.dbConnectionTimeout = dbConnectionTimeout;
        this.dbConnectionLeakThreshold = dbConnectionLeakThreshold;
        this.dbConnectionKeepaliveTime = dbConnectionKeepaliveTime;
        this.fvTimestampBuffer = fvTimestampBuffer;
        this.contextPath = contextPath;
        this.springActiveProfile = springActiveProfile;
        this.userAllowedStatuses = userAllowedStatuses;
        this.s3BucketName = s3BucketName;
        this.referAndRewardAuthTokenApiUrl = referAndRewardAuthTokenApiUrl;
        this.referAndRewardProcessCustomerApiUrl = referAndRewardProcessCustomerApiUrl;
        this.referAndRewardProcessTransactionApiUrl = referAndRewardProcessTransactionApiUrl;
        this.referAndRewardProcessEventApiUrl = referAndRewardProcessEventApiUrl;
        this.ssoAccessTokenApiUrl = ssoAccessTokenApiUrl;
        this.isUserStageCheckBypassEnable = isUserStageCheckBypassEnable;
        this.ssoTokenClientId = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, ssoTokenClientId);
        this.ssoTokenClientSecret = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, ssoTokenClientSecret);
        this.ssoTokenClientKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, ssoTokenClientKey);
        this.ssoResponseEncryptionKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, ssoResponseEncryptionKey);
        this.ssoAuthTokenApiUrl = ssoAuthTokenApiUrl;
        this.hashDigestSecretKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, hashDigestSecretKey);
        this.authTokenSecretKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, authTokenSecretKey);
        this.internalApiKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, internalApiKey);
        this.internalApiSecret = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, internalApiSecret);
        this.grantType = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, grantType);
        this.clientId = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, clientId);
        this.clientSecret = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, clientSecret);
        this.scope = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, scope);
        this.encryptionDecryptionSecretKeyIv = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, encryptionDecryptionSecretKeyIv);
        this.encryptionDecryptionSecretKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, encryptionDecryptionSecretKey);
        this.burnApiClientId = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, burnApiClientId);
        this.burnApiClientSecret = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, burnApiClientSecret);
        this.burnApiClientKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, burnApiClientKey);
        this.burnApiEncryptionKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, burnApiEncryptionKey);
        this.burnApiSubClientId = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, burnApiSubClientId);
        this.burnCoinOtp = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, burnCoinOtp);
        this.burnCoinInitiateOrderApiUrl = burnCoinInitiateOrderApiUrl;
        this.burnCoinConfirmOrderApiUrl = burnCoinConfirmOrderApiUrl;
        this.earnCoinReferAndRewardApiUrl = earnCoinReferAndRewardApiUrl;
        this.rewardsExpiredMaxDay = rewardsExpiredMaxDay;
        this.webEngageSqsUrl = webEngageSqsUrl;
        this.webEngageMaxRetryAttempts = webEngageMaxRetryAttempts;
        this.referAndRewardFileUrl = referAndRewardFileUrl;
        this.referAndRewardCustomerActivationApiUrl = referAndRewardCustomerActivationApiUrl;
        this.referAndRewardTransactionActivationApiUrl = referAndRewardTransactionActivationApiUrl;
        this.referAndRewardEventActivationApiUrl = referAndRewardEventActivationApiUrl;

        this.referralCodeLength = referralCodeLength;
        this.referralCodeExpiresInDays = referralCodeExpiresInDays;
        this.refereeAllowedStatuses = refereeAllowedStatuses;
        this.authDataFileS3BasePath = authDataFileS3BasePath;
        this.referralPointsEarned = referralPointsEarned;
        this.eventTypeList = eventTypeList;
        this.upiRewardCampaignConfigUrl = upiRewardCampaignConfigUrl;
        this.processTransactionRange = processTransactionRange;
        this.digitalGoldTransactionApiUrl = digitalGoldTransactionApiUrl;
        this.isdigitalGoldInputTypeGrams = isdigitalGoldInputTypeGrams;
        this.digitalGoldRewardQueueUrl = digitalGoldRewardQueueUrl;
        this.referAndRewardProcessTransactionApiUrlV2 =referAndRewardProcessTransactionApiUrlV2;
    }
}
