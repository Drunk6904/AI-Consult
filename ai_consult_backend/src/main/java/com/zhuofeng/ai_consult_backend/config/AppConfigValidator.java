package com.zhuofeng.ai_consult_backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class AppConfigValidator implements CommandLineRunner {

    @Value("${dify.api.url:}")
    private String difyApiUrl;

    @Value("${dify.workflow.api.key:}")
    private String difyWorkflowApiKey;

    @Value("${dify.chatflow.api.key:}")
    private String difyChatflowApiKey;

    @Value("${dify.dataset.api.key:}")
    private String difyDatasetApiKey;

    @Value("${dify.knowledge.base.id:}")
    private String difyKnowledgeBaseId;

    @Value("${dify.knowledge.private.base.id:}")
    private String difyKnowledgePrivateBaseId;

    @Value("${dify.feature.workflow.type:workflow}")
    private String workflowType;

    @Value("${jwt.secret.key:}")
    private String jwtSecretKey;

    @Value("${jwt.expiration.time:7200000}")
    private long jwtExpirationTime;

    @Value("${dify.streaming.enabled:enabled}")
    private String streamingEnabled;

    @Value("${dify.streaming.timeout:30}")
    private int streamingTimeout;

    @Value("${dify.streaming.retry.max:3}")
    private int streamingRetryMax;

    private static final int MIN_JWT_KEY_LENGTH = 32;
    private static final String[] VALID_WORKFLOW_TYPES = { "workflow", "chatflow" };
    private static final String[] VALID_STREAMING_VALUES = { "enabled", "disabled" };

    @Override
    public void run(String... args) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        if (isBlank(difyApiUrl)) {
            errors.add("DIFY_API_URL 未设置");
        }

        if (isBlank(difyWorkflowApiKey)) {
            errors.add("DIFY_WORKFLOW_API_KEY 未设置");
        }

        if (isBlank(difyChatflowApiKey)) {
            errors.add("DIFY_CHATFLOW_API_KEY 未设置");
        }

        if (isBlank(difyDatasetApiKey)) {
            errors.add("DIFY_DATASET_API_KEY 未设置");
        }

        if (isBlank(difyKnowledgeBaseId)) {
            errors.add("DIFY_KNOWLEDGE_BASE_ID 未设置");
        }

        if (isBlank(difyKnowledgePrivateBaseId)) {
            errors.add("DIFY_KNOWLEDGE_PRIVATE_BASE_ID 未设置");
        }

        if (isBlank(workflowType)) {
            warnings.add("FEATURE_FLAG_WORKFLOW_TYPE 未设置");
            workflowType = "workflow";
        } else if (!isValidWorkflowType(workflowType)) {
            errors.add("FEATURE_FLAG_WORKFLOW_TYPE 无效: " + workflowType);
        }

        if (isBlank(jwtSecretKey)) {
            errors.add("JWT_SECRET_KEY 未设置");
        } else if (jwtSecretKey.length() < MIN_JWT_KEY_LENGTH) {
            errors.add("JWT_SECRET_KEY 长度不足");
        }

        if (jwtExpirationTime <= 0) {
            warnings.add("JWT_EXPIRATION_TIME 无效");
        }

        if (isBlank(streamingEnabled)) {
            streamingEnabled = "enabled";
        } else if (!isValidStreamingValue(streamingEnabled)) {
            warnings.add("DIFY_STREAMING_ENABLED 无效");
            streamingEnabled = "enabled";
        }

        if (streamingTimeout <= 0) {
            warnings.add("DIFY_STREAMING_TIMEOUT 无效");
            streamingTimeout = 30;
        }

        if (streamingRetryMax < 0) {
            warnings.add("DIFY_STREAMING_RETRY_MAX 无效");
            streamingRetryMax = 3;
        }

        if (!errors.isEmpty()) {
            throw new IllegalStateException("配置验证失败: " + String.join(", ", errors));
        }
    }

    private boolean isBlank(String str) {
        return str == null || str.trim().isEmpty();
    }

    private boolean isValidWorkflowType(String type) {
        for (String validType : VALID_WORKFLOW_TYPES) {
            if (validType.equalsIgnoreCase(type)) {
                return true;
            }
        }
        return false;
    }

    private boolean isValidStreamingValue(String value) {
        for (String validValue : VALID_STREAMING_VALUES) {
            if (validValue.equalsIgnoreCase(value)) {
                return true;
            }
        }
        return false;
    }
}