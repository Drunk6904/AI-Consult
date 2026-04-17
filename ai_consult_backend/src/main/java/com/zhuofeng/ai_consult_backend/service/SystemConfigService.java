package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.config.AppProperties;
import com.zhuofeng.ai_consult_backend.model.SystemConfig;
import com.zhuofeng.ai_consult_backend.repository.SystemConfigRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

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
        List<SystemConfig> configs = systemConfigRepository.findAll();
        
        for (SystemConfig config : configs) {
            Map<String, Object> configData = new HashMap<>();
            configData.put("value", config.getConfigValue());
            configData.put("description", config.getDescription());
            configData.put("type", config.getConfigType());
            configData.put("isSensitive", config.getIsSensitive());
            result.put(config.getConfigKey(), configData);
        }
        
        return result;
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
        return getConfig(key).orElseGet(() -> {
            String envValue = getFromEnvironment(key);
            return envValue != null ? envValue : defaultValue;
        });
    }
    
    @Transactional
    public void updateConfig(String key, String value) {
        if (value == null) {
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
        List<SystemConfig> configs = systemConfigRepository.findAll();
        for (SystemConfig config : configs) {
            configCache.put(config.getConfigKey(), config.getConfigValue());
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
        return getConfigOrDefault("dify.api.url", appProperties.getDify().getApiUrl());
    }
    
    public String getDifyWorkflowApiKey() {
        return getConfigOrDefault("dify.workflow.api-key", appProperties.getDify().getWorkflowApiKey());
    }
    
    public String getDifyChatflowApiKey() {
        return getConfigOrDefault("dify.chatflow.api-key", appProperties.getDify().getChatflowApiKey());
    }
    
    public String getDifyDatasetApiKey() {
        return getConfigOrDefault("dify.dataset.api-key", appProperties.getDify().getDatasetApiKey());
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
