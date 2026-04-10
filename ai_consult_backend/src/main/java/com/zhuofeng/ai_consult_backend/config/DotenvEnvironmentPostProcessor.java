package com.zhuofeng.ai_consult_backend.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class DotenvEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final Set<String> ENV_VARS = Set.of(
            "DIFY_API_URL",
            "DIFY_WORKFLOW_API_KEY",
            "DIFY_CHATFLOW_API_KEY",
            "DIFY_DATASET_API_KEY",
            "DIFY_KNOWLEDGE_BASE_ID",
            "DIFY_KNOWLEDGE_PRIVATE_BASE_ID",
            "DIFY_WORKFLOW_ID",
            "DIFY_CHATFLOW_ID",
            "DIFY_WEBHOOK_URL",
            "DIFY_WEBHOOK_DEBUG_URL",
            "DIFY_STREAMING_ENABLED",
            "DIFY_STREAMING_TIMEOUT",
            "DIFY_STREAMING_RETRY_MAX",
            "FEATURE_FLAG_WORKFLOW_TYPE",
            "JWT_SECRET_KEY",
            "JWT_EXPIRATION_TIME",
            "DB_URL",
            "DB_DRIVER",
            "DB_USERNAME",
            "DB_PASSWORD",
            "MAX_FILE_SIZE",
            "MAX_REQUEST_SIZE",
            "CLIENT_LOGGED_IN_HISTORY_ENABLED",
            "CLIENT_GUEST_HISTORY_ENABLED",
            "CLIENT_LOCAL_HISTORY_LIMIT",
            "LLM_PROVIDER",
            "LLM_OLLAMA_BASE_URL",
            "LLM_OLLAMA_MODEL",
            "LLM_OPENAI_API_KEY",
            "LLM_OPENAI_BASE_URL",
            "LLM_OPENAI_MODEL",
            "CHUNKER_OUTLINE_SIZE",
            "CHUNKER_OUTLINE_OVERLAP",
            "CHUNKER_CONTENT_SIZE",
            "CHUNKER_CONTENT_OVERLAP"
    );

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        try {
            Dotenv dotenv = Dotenv.configure()
                    .directory("./")
                    .ignoreIfMissing()
                    .load();

            Map<String, Object> envProperties = new HashMap<>();
            int loadedCount = 0;

            for (String varName : ENV_VARS) {
                String value = dotenv.get(varName);
                if (value != null && !value.isEmpty()) {
                    envProperties.put(varName, value);
                    System.setProperty(varName, value);
                    loadedCount++;
                }
            }

            if (!envProperties.isEmpty()) {
                MapPropertySource propertySource = new MapPropertySource("dotenv", envProperties);
                environment.getPropertySources().addFirst(propertySource);
            }
        } catch (Exception e) {
            // Fallback to system env or defaults
        }
    }
}