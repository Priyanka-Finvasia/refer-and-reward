package com.finvasia.help.support.data.config;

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
    private boolean isUserStageCheckBypassEnable;
    private String categoryMappingFilePath;
    private String subCategoryMappingFilePath;
    private String questionAnswerMappingFilePath;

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
        @Value("${user.stage.check.bypass.enable}") boolean isUserStageCheckBypassEnable,
        @Value("${category.mapping.file.path}") String categoryMappingFilePath,
        @Value("${sub.category.mapping.file.path}") String subCategoryMappingFilePath,
        @Value("${question.answer.mapping.file.path}") String questionAnswerMappingFilePath
    ) {

        super();

        this.awsSecretManagerUtil = awsSecretManagerUtil;

        /*
         * Call AwsSecretManagerUtil's getSecretsByEnvironment() to get the data from
         * SecretManager as Map
         */
        Map<String, String> propertiesMap = awsSecretManagerUtil.getSecretsByEnvironment(
            springActiveProfile);

        this.fvTimestampBuffer = fvTimestampBuffer;
        this.contextPath = contextPath;
        this.springActiveProfile = springActiveProfile;
        this.userAllowedStatuses = userAllowedStatuses;
        this.s3BucketName = s3BucketName;
        this.userAuthDynamoTableName = userAuthDynamoTableName;
        this.isUserStageCheckBypassEnable = isUserStageCheckBypassEnable;
        this.categoryMappingFilePath = categoryMappingFilePath;
        this.subCategoryMappingFilePath = subCategoryMappingFilePath;
        this.questionAnswerMappingFilePath = questionAnswerMappingFilePath;
        this.hashDigestSecretKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(
            propertiesMap,
            hashDigestSecretKey);
        this.authTokenSecretKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(
            propertiesMap,
            authTokenSecretKey);
        this.apiKey = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap, apiKey);
        this.apiSecret = awsSecretManagerUtil.getUpdatedValueFromPropertiesMap(propertiesMap,
            apiSecret);
    }
}
