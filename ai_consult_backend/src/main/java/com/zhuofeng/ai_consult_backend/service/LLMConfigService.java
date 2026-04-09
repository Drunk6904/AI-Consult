package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.dto.LLMConfigDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
public class LLMConfigService {

    private final SystemConfigService systemConfigService;

    public LLMConfigService(SystemConfigService systemConfigService) {
        this.systemConfigService = systemConfigService;
    }

    public LLMConfigDTO getLLMConfig() {
        return new LLMConfigDTO(
            getLlmProvider(),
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
        
        if (configDTO.getLlmProvider() != null) {
            configs.put("llm.provider", configDTO.getLlmProvider());
        }
        if (configDTO.getOllamaBaseUrl() != null) {
            configs.put("llm.ollama.baseUrl", configDTO.getOllamaBaseUrl());
        }
        if (configDTO.getOllamaModel() != null) {
            configs.put("llm.ollama.model", configDTO.getOllamaModel());
        }
        if (configDTO.getOpenaiApiKey() != null) {
            configs.put("llm.openai.apiKey", configDTO.getOpenaiApiKey());
        }
        if (configDTO.getOpenaiBaseUrl() != null) {
            configs.put("llm.openai.baseUrl", configDTO.getOpenaiBaseUrl());
        }
        if (configDTO.getOpenaiModel() != null) {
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
        return systemConfigService.getConfigOrDefault("llm.provider", "openai");
    }

    public String getOllamaBaseUrl() {
        return systemConfigService.getConfigOrDefault("llm.ollama.baseUrl", "http://localhost:11434");
    }

    public String getOllamaModel() {
        return systemConfigService.getConfigOrDefault("llm.ollama.model", "llama2");
    }

    public String getOpenaiApiKey() {
        return systemConfigService.getConfigOrDefault("llm.openai.apiKey", "");
    }

    public String getOpenaiBaseUrl() {
        return systemConfigService.getConfigOrDefault("llm.openai.baseUrl", "https://api.openai.com/v1");
    }

    public String getOpenaiModel() {
        return systemConfigService.getConfigOrDefault("llm.openai.model", "gpt-3.5-turbo");
    }

    public Integer getChunkerOutlineSize() {
        String value = systemConfigService.getConfigOrDefault("chunker.outline.size", "1000");
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 1000;
        }
    }

    public Integer getChunkerOutlineOverlap() {
        String value = systemConfigService.getConfigOrDefault("chunker.outline.overlap", "100");
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 100;
        }
    }

    public Integer getChunkerContentSize() {
        String value = systemConfigService.getConfigOrDefault("chunker.content.size", "500");
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 500;
        }
    }

    public Integer getChunkerContentOverlap() {
        String value = systemConfigService.getConfigOrDefault("chunker.content.overlap", "50");
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 50;
        }
    }
}
