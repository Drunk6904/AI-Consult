package com.zhuofeng.ai_consult_backend.service.llm;

import com.zhuofeng.ai_consult_backend.service.LLMConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LLMClientFactory {

    private final OllamaClient ollamaClient;
    private final OpenApiClient openApiClient;
    private final LLMConfigService llmConfigService;

    @Autowired
    public LLMClientFactory(OllamaClient ollamaClient, OpenApiClient openApiClient, LLMConfigService llmConfigService) {
        this.ollamaClient = ollamaClient;
        this.openApiClient = openApiClient;
        this.llmConfigService = llmConfigService;
    }

    public LLMClient getCurrentLLMClient() {
        String provider = llmConfigService.getLlmProvider();
        log.info("当前LLM提供商: {}", provider);
        
        if ("ollama".equalsIgnoreCase(provider)) {
            return ollamaClient;
        } else if ("openai".equalsIgnoreCase(provider) || "compatible".equalsIgnoreCase(provider)) {
            return openApiClient;
        } else {
            log.warn("未知的LLM提供商: {}，默认使用Ollama", provider);
            return ollamaClient;
        }
    }
}
