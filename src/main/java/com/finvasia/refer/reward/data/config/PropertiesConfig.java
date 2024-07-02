package com.finvasia.refer.reward.data.config;

import com.finvasia.common.utils.AwsSecretManagerUtil;
import java.util.Map;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Configuration;

@Configuration
@Getter
@RefreshScope
/* @formatter:off */
public class PropertiesConfig {

    public String apiKey;
    public String apiSecret;
    private AwsSecretManagerUtil awsSecretManagerUtil;
    private int fvTimestampBuffer;
    private String hashDigestSecretKey;
    private String authTokenSecretKey;
    private String contextPath;
    private String springActiveProfile;
    private String userAllowedStatuses;
    private String s3BucketName;
    private String userAuthDynamoTableName;
    private String grantType;
    private String clientId;
    private String clientSecret;
    private String scope;
    private String referAndRewardAuthTokenApiUrl;
    private String referAndRewardProcessCustomerApiUrl;
    private String referAndRewardProcessTransactionApiUrl;
    private String referAndRewardProcessEventApiUrl;
    private boolean isUserStageCheckBypassEnable;
    private String encryptionDecryptionSecretKey;
    private String encryptionDecryptionSecretKeyIv;
    private String dbUrl;
    private String dbUsername;
    private String dbPassword;
    private String ssoAccessTokenApiUrl;
    private String ssoTokenClientId;
    private String ssoTokenClientSecret;
    private String ssoTokenClientKey;
    private String ssoResponseEncryptionKey;
    private String ssoAuthTokenApiUrl;

    public PropertiesConfig(AwsSecretManagerUtil awsSecretManagerUtil,
        @Value("${fv.timestamp.buffer.count}") int fvTimestampBuffer,
        @Value("${hash.digest.secret.key}") String hashDigestSecretKey,
        @Value("${auth.token.secret.key}") String authTokenSecretKey,
        @Value("${server.servlet.context-path}") String contextPath,
        @Value("${spring.profiles.active}") String springActiveProfile,
        @Value("${user.allowed.statuses}") String userAllowedStatuses,
        @Value("${api.key}") String apiKey,
        @Value("${api.secret}") String apiSecret,
        @Value("${s3.bucket.name}") String s3BucketName,
        @Value("${user.auth.dynamo.table.name}") String userAuthDynamoTableName,
        @Value("${grant.type}") String grantType,
        @Value("${client.id}") String clientId,
        @Value("${client.secret}") String clientSecret,
        @Value("${scope}") String scope,
        @Value("${db.url}") String dbUrl,
        @Value("${db.username}") String dbUsername,
        @Value("${db.password}") String dbPassword,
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
        @Value("${sso.auth.token.api.url}") String ssoAuthTokenApiUrl
    ) {

        super();

        this.awsSecretManagerUtil = awsSecretManagerUtil;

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
        this.apiKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, apiKey);
        this.apiSecret = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap,
            apiSecret);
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

    }
}
