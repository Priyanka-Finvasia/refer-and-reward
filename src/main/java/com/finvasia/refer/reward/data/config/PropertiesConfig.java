package com.finvasia.refer.reward.data.config;

import com.finvasia.common.utils.AwsSecretManagerUtil;
import java.util.List;
import java.util.Set;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
@Getter
@RefreshScope
/* @formatter:off */
public class PropertiesConfig {

    private final String internalApiKey;
    private final String internalApiSecret;
    private final AwsSecretManagerUtil awsSecretManagerUtil;
    private final int fvTimestampBuffer;
    private final String hashDigestSecretKey;
    private final String authTokenSecretKey;
    private final String contextPath;
    private final String springActiveProfile;
    private final String userAllowedStatuses;
    private final String s3BucketName;
    private final String userAuthDynamoTableName;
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
    private final String rewardsExpiredMaxDay;
    private final String earnCashbackMessageDetails;
    private final String earnBoostMessageDetails;
    private final String webEngageEventsApiUrl;
    private final int webEngageMaxRetryAttempts;
    private final String webEngageFailedEventsSqsBaseUrl;
    private final String webEngageFailedEventsQueueName;
    private final int miniMumBankAccountLinked;
    private final int fkycCompletedWithInMonth;
    private final String fkycWebEngageEventTitle;
    private final String onboardingWebEngageEventTitle;
    private final String accountAggregatorWebEngageEventTitle;
    private final String rewardBillPaymentInsuranceAmountCritea;
    private final String rewardBillPaymentAmountCriteria;
    private final String  impsCriteria;
    private final String  rtgsCriteria ;
    private final String  neftCriteria ;
    private final Set<String> referAndRewardBillPaymentTransactionCriteria;
    private final List<String> eventType;
    private final Set<String> referAndRewardBillPaymentCategoryType;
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
        @Value("${user.auth.dynamo.table.name}") String userAuthDynamoTableName,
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
        @Value("${burn.api.client.secret}")  String burnApiClientSecret,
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
        @Value("${rewards.expired.max.day}") String rewardsExpiredMaxDay,
        @Value("${earn.cashback.message.details}") String earnCashbackMessageDetails,
        @Value("${earn.boost.message.details}")String earnBoostMessageDetails,
        @Value("${web.engage.events.api.url}") String webEngageEventsApiUrl,
        @Value("${web.engage.max.retry.attempts}") int webEngageMaxRetryAttempts,
        @Value("${web.engage.failed.events.sqs.base.url}") String webEngageFailedEventsSqsBaseUrl,
        @Value("${web.engage.failed.events.sqs.queue.name}") String webEngageFailedEventsQueueName,
        @Value("${minimum.bank.account.number.linked}") int miniMumBankAccountLinked,
        @Value("${fkyc.completed.with.in.month}") int fkycCompletedWithInMonth,
        @Value("${fkyc.web.engage.event.title}")  String fkycWebEngageEventTitle,
        @Value("${onboarding.web.engage.event.title}")String onboardingWebEngageEventTitle,
        @Value("${account.aggregator.web.engage.event.title}") String accountAggregatorWebEngageEventTitle,
        @Value("#{'${refer.and.reward.bill.payment.transaction.criteria}'.split(',')}") Set<String> referAndRewardBillPaymentTransactionCriteria,
        @Value("#{'${refer.and.reward.bill.payment.category.type}'.split(',')}") Set<String> referAndRewardBillPaymentCategoryType,
        @Value("${event.type}") List<String> eventType,
        @Value("${reward.bill.payment.insurance.amount.criteria}") String rewardBillPaymentInsuranceAmountCriter,
        @Value("${reward.bill.payment.amount.criteria}")String rewardBillPaymentAmountCriteria,

        @Value("${reward.bank.imps.amount.criteria}") String impsCriteria,
        @Value("${reward.bank.rtgs.amount.criteria}") String rtgsCriteria,
        @Value("${reward.bank.neft.amount.criteria}") String neftCriteria
        ) {
        super();

        this.awsSecretManagerUtil = awsSecretManagerUtil;
        this.burnCoinProgramCode = burnCoinProgramCode;
        this.burnCoinCustomerIdentificationMethod = burnCoinCustomerIdentificationMethod;
        this.burnCoinBalanceApiUrl = burnCoinBalanceApiUrl;
        this.earnCashbackMessageDetails = earnCashbackMessageDetails;
        this.earnBoostMessageDetails = earnBoostMessageDetails;
        this.fkycWebEngageEventTitle = fkycWebEngageEventTitle;
        this.onboardingWebEngageEventTitle = onboardingWebEngageEventTitle;
        this.accountAggregatorWebEngageEventTitle = accountAggregatorWebEngageEventTitle;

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
        this.fvTimestampBuffer = fvTimestampBuffer;
        this.contextPath = contextPath;
        this.springActiveProfile = springActiveProfile;
        this.userAllowedStatuses = userAllowedStatuses;
        this.s3BucketName = s3BucketName;
        this.userAuthDynamoTableName = userAuthDynamoTableName;
        this.referAndRewardAuthTokenApiUrl = referAndRewardAuthTokenApiUrl;
        this.referAndRewardProcessCustomerApiUrl = referAndRewardProcessCustomerApiUrl;
        this.referAndRewardProcessTransactionApiUrl = referAndRewardProcessTransactionApiUrl;
        this.referAndRewardProcessEventApiUrl = referAndRewardProcessEventApiUrl;
        this.ssoAccessTokenApiUrl = ssoAccessTokenApiUrl;
        this.isUserStageCheckBypassEnable = isUserStageCheckBypassEnable;
        this.ssoTokenClientId = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap,
            ssoTokenClientId);
        this.ssoTokenClientSecret = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap,
            ssoTokenClientSecret);
        this.ssoTokenClientKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap,
            ssoTokenClientKey);
        this.ssoResponseEncryptionKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap,
            ssoResponseEncryptionKey);
        this.ssoAuthTokenApiUrl = ssoAuthTokenApiUrl;
        this.hashDigestSecretKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(
            propertiesMap,
            hashDigestSecretKey);
        this.authTokenSecretKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(
            propertiesMap,
            authTokenSecretKey);
        this.internalApiKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, internalApiKey);
        this.internalApiSecret = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap,
            internalApiSecret);
        this.grantType = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap,
            grantType);
        this.clientId = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap,
            clientId);
        this.clientSecret = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap,
            clientSecret);
        this.scope = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap,
            scope);
        this.encryptionDecryptionSecretKeyIv = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(
            propertiesMap,
            encryptionDecryptionSecretKeyIv);
        this.encryptionDecryptionSecretKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(
            propertiesMap,
            encryptionDecryptionSecretKey);
        this.burnApiClientId = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, burnApiClientId);
        this.burnApiClientSecret = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, burnApiClientSecret);
        this.burnApiClientKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, burnApiClientKey);
        this.burnApiEncryptionKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, burnApiEncryptionKey);
        this.burnApiSubClientId = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, burnApiSubClientId);
        this.burnCoinOtp = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap,burnCoinOtp);
        this.burnCoinInitiateOrderApiUrl = burnCoinInitiateOrderApiUrl;
        this.burnCoinConfirmOrderApiUrl = burnCoinConfirmOrderApiUrl;
        this.earnCoinReferAndRewardApiUrl = earnCoinReferAndRewardApiUrl;
        this.rewardsExpiredMaxDay = rewardsExpiredMaxDay;
        this.webEngageEventsApiUrl = webEngageEventsApiUrl;
        this.webEngageMaxRetryAttempts = webEngageMaxRetryAttempts;
        this.webEngageFailedEventsSqsBaseUrl = webEngageFailedEventsSqsBaseUrl;
        this.webEngageFailedEventsQueueName = webEngageFailedEventsQueueName;
        this.miniMumBankAccountLinked = miniMumBankAccountLinked;
        this.fkycCompletedWithInMonth = fkycCompletedWithInMonth;
        this.rewardBillPaymentInsuranceAmountCritea = rewardBillPaymentInsuranceAmountCriter;
        this.rewardBillPaymentAmountCriteria = rewardBillPaymentAmountCriteria;
        this.impsCriteria = impsCriteria;
        this.rtgsCriteria = rtgsCriteria;
        this.neftCriteria = neftCriteria;
        this.referAndRewardBillPaymentTransactionCriteria = referAndRewardBillPaymentTransactionCriteria;
        this.eventType = eventType;
        this.referAndRewardBillPaymentCategoryType=referAndRewardBillPaymentCategoryType;
    }
}
