package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.config.AppProperties;
import com.zhuofeng.ai_consult_backend.dto.LLMConfigDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
public class LLMConfigService {

    private final SystemConfigService systemConfigService;
    private final AppProperties appProperties;

    @Autowired
    public LLMConfigService(SystemConfigService systemConfigService, AppProperties appProperties) {
        this.systemConfigService = systemConfigService;
        this.appProperties = appProperties;
    }

    public LLMConfigDTO getLLMConfig() {
        return new LLMConfigDTO(
            getLlmProvider(),
            getLlmParallelCount(),
            getOllamaBaseUrl(),
            getOllamaModel(),
            getOpenaiApiKey(),
            getOpenaiBaseUrl(),
            getOpenaiModel(),
            getChunkerOutlineSize(),
            getChunkerOutlineOverlap(),
            getChunkerContentSize(),
            getChunkerContentOverlap()
        );
    }

    @Transactional
    public void updateLLMConfig(LLMConfigDTO configDTO) {
        Map<String, String> configs = new HashMap<>();

        if (configDTO.getLlmProvider() != null && !configDTO.getLlmProvider().trim().isEmpty()) {
            configs.put("llm.provider", configDTO.getLlmProvider());
        }
        if (configDTO.getLlmParallelCount() != null) {
            configs.put("llm.parallel.count", configDTO.getLlmParallelCount().toString());
        }
        if (configDTO.getOllamaBaseUrl() != null && !configDTO.getOllamaBaseUrl().trim().isEmpty()) {
            configs.put("llm.ollama.baseUrl", configDTO.getOllamaBaseUrl());
        }
        if (configDTO.getOllamaModel() != null && !configDTO.getOllamaModel().trim().isEmpty()) {
            configs.put("llm.ollama.model", configDTO.getOllamaModel());
        }
        if (configDTO.getOpenaiApiKey() != null && !configDTO.getOpenaiApiKey().trim().isEmpty()) {
            configs.put("llm.openai.apiKey", configDTO.getOpenaiApiKey());
        }
        if (configDTO.getOpenaiBaseUrl() != null && !configDTO.getOpenaiBaseUrl().trim().isEmpty()) {
            configs.put("llm.openai.baseUrl", configDTO.getOpenaiBaseUrl());
        }
        if (configDTO.getOpenaiModel() != null && !configDTO.getOpenaiModel().trim().isEmpty()) {
            configs.put("llm.openai.model", configDTO.getOpenaiModel());
        }
        if (configDTO.getChunkerOutlineSize() != null) {
            configs.put("chunker.outline.size", configDTO.getChunkerOutlineSize().toString());
        }
        if (configDTO.getChunkerOutlineOverlap() != null) {
            configs.put("chunker.outline.overlap", configDTO.getChunkerOutlineOverlap().toString());
        }
        if (configDTO.getChunkerContentSize() != null) {
            configs.put("chunker.content.size", configDTO.getChunkerContentSize().toString());
        }
        if (configDTO.getChunkerContentOverlap() != null) {
            configs.put("chunker.content.overlap", configDTO.getChunkerContentOverlap().toString());
        }

        systemConfigService.updateConfigs(configs);
    }

    public String getLlmProvider() {
        return systemConfigService.getConfigOrDefault("llm.provider", appProperties.getLlm().getProvider());
    }

    public String getOllamaBaseUrl() {
        return systemConfigService.getConfigOrDefault("llm.ollama.baseUrl", appProperties.getLlm().getOllamaBaseUrl());
    }

    public String getOllamaModel() {
        return systemConfigService.getConfigOrDefault("llm.ollama.model", appProperties.getLlm().getOllamaModel());
    }

    public String getOpenaiApiKey() {
        return systemConfigService.getConfigOrDefault("llm.openai.apiKey", appProperties.getLlm().getOpenaiApiKey());
    }

    public String getOpenaiBaseUrl() {
        return systemConfigService.getConfigOrDefault("llm.openai.baseUrl", appProperties.getLlm().getOpenaiBaseUrl());
    }

    public String getOpenaiModel() {
        return systemConfigService.getConfigOrDefault("llm.openai.model", appProperties.getLlm().getOpenaiModel());
    }

    public Integer getChunkerOutlineSize() {
        String value = systemConfigService.getConfigOrDefault("chunker.outline.size", String.valueOf(appProperties.getLlm().getChunkerOutlineSize()));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return appProperties.getLlm().getChunkerOutlineSize();
        }
    }

    public Integer getChunkerOutlineOverlap() {
        String value = systemConfigService.getConfigOrDefault("chunker.outline.overlap", String.valueOf(appProperties.getLlm().getChunkerOutlineOverlap()));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return appProperties.getLlm().getChunkerOutlineOverlap();
        }
    }

    public Integer getChunkerContentSize() {
        String value = systemConfigService.getConfigOrDefault("chunker.content.size", String.valueOf(appProperties.getLlm().getChunkerContentSize()));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return appProperties.getLlm().getChunkerContentSize();
        }
    }

    public Integer getChunkerContentOverlap() {
        String value = systemConfigService.getConfigOrDefault("chunker.content.overlap", String.valueOf(appProperties.getLlm().getChunkerContentOverlap()));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return appProperties.getLlm().getChunkerContentOverlap();
        }
    }

    public Integer getLlmParallelCount() {
        String value = systemConfigService.getConfigOrDefault("llm.parallel.count", String.valueOf(appProperties.getLlm().getParallelCount()));
        try {
            int count = Integer.parseInt(value);
            return Math.max(1, Math.min(count, 20));
        } catch (NumberFormatException e) {
            return appProperties.getLlm().getParallelCount();
        }
    }

    public LLMConfigDTO getDefaultLLMConfig() {
        return new LLMConfigDTO(
            appProperties.getLlm().getProvider(),
            appProperties.getLlm().getParallelCount(),
            appProperties.getLlm().getOllamaBaseUrl(),
            appProperties.getLlm().getOllamaModel(),
            appProperties.getLlm().getOpenaiApiKey(),
            appProperties.getLlm().getOpenaiBaseUrl(),
            appProperties.getLlm().getOpenaiModel(),
            appProperties.getLlm().getChunkerOutlineSize(),
            appProperties.getLlm().getChunkerOutlineOverlap(),
            appProperties.getLlm().getChunkerContentSize(),
            appProperties.getLlm().getChunkerContentOverlap()
        );
    }

    @Transactional
    public void resetToDefaults() {
        LLMConfigDTO defaults = getDefaultLLMConfig();
        updateLLMConfig(defaults);
    }
}
