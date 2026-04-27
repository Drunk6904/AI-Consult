package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.config.AppProperties;
import com.zhuofeng.ai_consult_backend.model.SystemConfig;
import com.zhuofeng.ai_consult_backend.repository.SystemConfigRepository;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class SystemConfigService {
    
    private final SystemConfigRepository systemConfigRepository;
    private final AppProperties appProperties;
    
    @Autowired
    @Lazy
    private DifyService difyService;
    
    private final Map<String, String> configCache = new ConcurrentHashMap<>();
    
    public SystemConfigService(SystemConfigRepository systemConfigRepository, AppProperties appProperties) {
        this.systemConfigRepository = systemConfigRepository;
        this.appProperties = appProperties;
    }
    
    public Map<String, Object> getAllConfigs() {
        Map<String, Object> result = new HashMap<>();
        
        Map<String, Map<String, Object>> configDefinitions = getConfigDefinitions();
        
        for (Map.Entry<String, Map<String, Object>> entry : configDefinitions.entrySet()) {
            String key = entry.getKey();
            Map<String, Object> def = entry.getValue();
            
            Map<String, Object> configData = new HashMap<>();
            configData.put("value", def.get("defaultValue"));
            configData.put("description", def.get("description"));
            configData.put("type", def.get("type"));
            configData.put("isSensitive", def.get("isSensitive"));
            result.put(key, configData);
        }
        
        List<SystemConfig> configs = systemConfigRepository.findAll();
        for (SystemConfig config : configs) {
            String key = config.getConfigKey();
            if (result.containsKey(key)) {
                @SuppressWarnings("unchecked")
                Map<String, Object> configData = (Map<String, Object>) result.get(key);
                configData.put("value", config.getConfigValue());
                if (config.getDescription() != null) {
                    configData.put("description", config.getDescription());
                }
                if (config.getConfigType() != null) {
                    configData.put("type", config.getConfigType());
                }
                if (config.getIsSensitive() != null) {
                    configData.put("isSensitive", config.getIsSensitive());
                }
            } else {
                Map<String, Object> configData = new HashMap<>();
                configData.put("value", config.getConfigValue());
                configData.put("description", config.getDescription());
                configData.put("type", config.getConfigType());
                configData.put("isSensitive", config.getIsSensitive());
                result.put(key, configData);
            }
        }
        
        return result;
    }
    
    private Map<String, Map<String, Object>> getConfigDefinitions() {
        Map<String, Map<String, Object>> definitions = new HashMap<>();
        
        definitions.put("dify.api.url", createConfigDef(
            appProperties.getDify().getApiUrl(),
            "Dify API基础URL",
            "string",
            false
        ));
        
        definitions.put("dify.workflow.api-key", createConfigDef(
            appProperties.getDify().getWorkflowApiKey(),
            "Workflow API Key",
            "string",
            true
        ));
        
        definitions.put("dify.chatflow.api-key", createConfigDef(
            appProperties.getDify().getChatflowApiKey(),
            "Chatflow API Key",
            "string",
            true
        ));
        
        definitions.put("dify.dataset.api-key", createConfigDef(
            appProperties.getDify().getDatasetApiKey(),
            "Dataset API Key",
            "string",
            true
        ));
        
        definitions.put("dify.knowledge-base.id", createConfigDef(
            appProperties.getDify().getKnowledgeBaseId(),
            "公开知识库ID",
            "string",
            false
        ));
        
        definitions.put("dify.knowledge-private-base.id", createConfigDef(
            appProperties.getDify().getKnowledgePrivateBaseId(),
            "私有知识库ID",
            "string",
            false
        ));
        
        definitions.put("dify.webhook.url", createConfigDef(
            appProperties.getDify().getWebhookUrl() != null ? appProperties.getDify().getWebhookUrl() : "",
            "Webhook URL",
            "string",
            false
        ));
        
        definitions.put("client.logged-in.history.enabled", createConfigDef(
            String.valueOf(appProperties.getClient().isLoggedInHistoryEnabled()),
            "登录用户历史记录开关",
            "boolean",
            false
        ));
        
        definitions.put("client.guest.history.enabled", createConfigDef(
            String.valueOf(appProperties.getClient().isGuestHistoryEnabled()),
            "游客历史记录开关",
            "boolean",
            false
        ));
        
        definitions.put("client.local.history.limit", createConfigDef(
            String.valueOf(appProperties.getClient().getLocalHistoryLimit()),
            "本地历史记录保留条数",
            "number",
            false
        ));
        
        definitions.put("llm.provider", createConfigDef(
            appProperties.getLlm().getProvider(),
            "LLM提供者",
            "string",
            false
        ));
        
        definitions.put("llm.parallel.count", createConfigDef(
            String.valueOf(appProperties.getLlm().getParallelCount()),
            "LLM并行调用数量",
            "number",
            false
        ));
        
        definitions.put("llm.ollama.baseUrl", createConfigDef(
            appProperties.getLlm().getOllamaBaseUrl(),
            "Ollama API地址",
            "string",
            false
        ));
        
        definitions.put("llm.ollama.model", createConfigDef(
            appProperties.getLlm().getOllamaModel(),
            "Ollama模型名称",
            "string",
            false
        ));
        
        definitions.put("llm.openai.apiKey", createConfigDef(
            appProperties.getLlm().getOpenaiApiKey(),
            "OpenAI API密钥",
            "string",
            true
        ));
        
        definitions.put("llm.openai.baseUrl", createConfigDef(
            appProperties.getLlm().getOpenaiBaseUrl(),
            "OpenAI API地址",
            "string",
            false
        ));
        
        definitions.put("llm.openai.model", createConfigDef(
            appProperties.getLlm().getOpenaiModel(),
            "OpenAI模型名称",
            "string",
            false
        ));
        
        definitions.put("chunker.outline.size", createConfigDef(
            String.valueOf(appProperties.getLlm().getChunkerOutlineSize()),
            "大纲分块大小",
            "number",
            false
        ));
        
        definitions.put("chunker.outline.overlap", createConfigDef(
            String.valueOf(appProperties.getLlm().getChunkerOutlineOverlap()),
            "大纲分块重叠",
            "number",
            false
        ));
        
        definitions.put("chunker.content.size", createConfigDef(
            String.valueOf(appProperties.getLlm().getChunkerContentSize()),
            "内容分块大小",
            "number",
            false
        ));
        
        definitions.put("chunker.content.overlap", createConfigDef(
            String.valueOf(appProperties.getLlm().getChunkerContentOverlap()),
            "内容分块重叠",
            "number",
            false
        ));
        
        return definitions;
    }
    
    private Map<String, Object> createConfigDef(String defaultValue, String description, String type, Boolean isSensitive) {
        Map<String, Object> def = new HashMap<>();
        def.put("defaultValue", defaultValue != null ? defaultValue : "");
        def.put("description", description);
        def.put("type", type);
        def.put("isSensitive", isSensitive);
        return def;
    }
    
    public Optional<String> getConfig(String key) {
        if (configCache.containsKey(key)) {
            return Optional.ofNullable(configCache.get(key));
        }

        Optional<SystemConfig> configOpt = systemConfigRepository.findByConfigKey(key);
        if (configOpt.isPresent()) {
            String value = configOpt.get().getConfigValue();
            if (value != null) {
                configCache.put(key, value);
            }
            return Optional.ofNullable(value);
        }

        return Optional.empty();
    }
    
    public String getConfigOrDefault(String key, String defaultValue) {
        Optional<String> configValue = getConfig(key);
        if (configValue.isPresent()) {
            String value = configValue.get();
            if (value != null && !value.trim().isEmpty()) {
                return value;
            }
        }
        String envValue = getFromEnvironment(key);
        if (envValue != null && !envValue.trim().isEmpty()) {
            return envValue;
        }
        return defaultValue;
    }
    
    @Transactional
    public void updateConfig(String key, String value) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }

        SystemConfig config = systemConfigRepository.findByConfigKey(key)
            .orElseGet(() -> {
                SystemConfig newConfig = new SystemConfig();
                newConfig.setConfigKey(key);
                return newConfig;
            });

        config.setConfigValue(value);
        systemConfigRepository.save(config);

        configCache.put(key, value);
    }
    
    @Transactional
    public void updateConfigs(Map<String, String> configs) {
        for (Map.Entry<String, String> entry : configs.entrySet()) {
            updateConfig(entry.getKey(), entry.getValue());
        }
        
        if (difyService != null) {
            difyService.refreshConfig();
        }
    }
    
    public void refreshCache() {
        configCache.clear();
        cleanEmptyConfigs();
        List<SystemConfig> configs = systemConfigRepository.findAll();
        for (SystemConfig config : configs) {
            configCache.put(config.getConfigKey(), config.getConfigValue());
        }
    }
    
    @Transactional
    public void cleanEmptyConfigs() {
        List<SystemConfig> configs = systemConfigRepository.findAll();
        for (SystemConfig config : configs) {
            if (config.getConfigValue() == null || config.getConfigValue().trim().isEmpty()) {
                log.info("Removing empty config: {}", config.getConfigKey());
                systemConfigRepository.delete(config);
            }
        }
    }
    
    private String getFromEnvironment(String key) {
        String envKey = convertToEnvKey(key);
        return System.getenv(envKey);
    }
    
    private String convertToEnvKey(String key) {
        return key.toUpperCase().replace('.', '_').replace('-', '_');
    }
    
    public String getDifyApiUrl() {
        String value = getConfigOrDefault("dify.api.url", appProperties.getDify().getApiUrl());
        return (value == null || value.trim().isEmpty()) ? "http://localhost/v1" : value;
    }
    
    public String getDifyWorkflowApiKey() {
        return getConfigOrDefault("dify.workflow.api-key", appProperties.getDify().getWorkflowApiKey());
    }
    
    public String getDifyChatflowApiKey() {
        return getConfigOrDefault("dify.chatflow.api-key", appProperties.getDify().getChatflowApiKey());
    }
    
    public String getDifyDatasetApiKey() {
        String value = getConfigOrDefault("dify.dataset.api-key", appProperties.getDify().getDatasetApiKey());
        log.debug("getDifyDatasetApiKey: {} (length: {})", value != null ? "***" + value.substring(Math.max(0, value.length() - 4)) : "null", value != null ? value.length() : 0);
        return value;
    }
    
    public String getDifyKnowledgeBaseId() {
        return getConfigOrDefault("dify.knowledge-base.id", appProperties.getDify().getKnowledgeBaseId());
    }
    
    public String getDifyKnowledgePrivateBaseId() {
        return getConfigOrDefault("dify.knowledge-private-base.id", appProperties.getDify().getKnowledgePrivateBaseId());
    }
    
    public String getDifyWebhookUrl() {
        return getConfigOrDefault("dify.webhook.url", appProperties.getDify().getWebhookUrl());
    }

    public String getDifyLoggedInWorkflowId() {
        return getConfigOrDefault("dify.workflow.logged-in.id", appProperties.getDify().getLoggedInWorkflowId());
    }

    public String getDifyGuestWorkflowId() {
        return getConfigOrDefault("dify.workflow.guest.id", appProperties.getDify().getGuestWorkflowId());
    }

    public Map<String, String> getDefaultConfigs() {
        Map<String, String> defaults = new HashMap<>();
        defaults.put("dify.api.url", appProperties.getDify().getApiUrl());
        defaults.put("dify.workflow.api-key", appProperties.getDify().getWorkflowApiKey());
        defaults.put("dify.chatflow.api-key", appProperties.getDify().getChatflowApiKey());
        defaults.put("dify.dataset.api-key", appProperties.getDify().getDatasetApiKey());
        defaults.put("dify.knowledge-base.id", appProperties.getDify().getKnowledgeBaseId());
        defaults.put("dify.knowledge-private-base.id", appProperties.getDify().getKnowledgePrivateBaseId());
        defaults.put("dify.workflow.logged-in.id", appProperties.getDify().getLoggedInWorkflowId());
        defaults.put("dify.workflow.guest.id", appProperties.getDify().getGuestWorkflowId());

        String webhookUrl = appProperties.getDify().getWebhookUrl();
        if (webhookUrl != null && !webhookUrl.isEmpty()) {
            defaults.put("dify.webhook.url", webhookUrl);
        }

        defaults.put("client.logged-in.history.enabled", String.valueOf(appProperties.getClient().isLoggedInHistoryEnabled()));
        defaults.put("client.guest.history.enabled", String.valueOf(appProperties.getClient().isGuestHistoryEnabled()));
        defaults.put("client.local.history.limit", String.valueOf(appProperties.getClient().getLocalHistoryLimit()));

        return defaults;
    }

    @Transactional
    public void resetToDefaults() {
        Map<String, String> defaults = getDefaultConfigs();
        updateConfigs(defaults);
    }

    public Boolean getClientLoggedInHistoryEnabled() {
        String value = getConfigOrDefault("client.logged-in.history.enabled", String.valueOf(appProperties.getClient().isLoggedInHistoryEnabled()));
        return Boolean.parseBoolean(value);
    }

    public Boolean getClientGuestHistoryEnabled() {
        String value = getConfigOrDefault("client.guest.history.enabled", String.valueOf(appProperties.getClient().isGuestHistoryEnabled()));
        return Boolean.parseBoolean(value);
    }

    public Integer getClientLocalHistoryLimit() {
        String value = getConfigOrDefault("client.local.history.limit", String.valueOf(appProperties.getClient().getLocalHistoryLimit()));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return appProperties.getClient().getLocalHistoryLimit();
        }
    }
}
