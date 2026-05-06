package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.config.AppProperties;
import com.zhuofeng.ai_consult_backend.dto.LLMConfigDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class LLMConfigServiceTest {

    @Mock
    private SystemConfigService systemConfigService;

    private AppProperties appProperties;

    private LLMConfigService llmConfigService;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        llmConfigService = new LLMConfigService(systemConfigService, appProperties);
    }

    @Test
    void testGetLLMConfig() {
        when(systemConfigService.getConfigOrDefault("llm.provider", "openai")).thenReturn("ollama");
        when(systemConfigService.getConfigOrDefault("llm.parallel.count", "5")).thenReturn("10");
        when(systemConfigService.getConfigOrDefault("llm.ollama.baseUrl", "http://localhost:11434"))
                .thenReturn("http://test-ollama:11434");
        when(systemConfigService.getConfigOrDefault("llm.ollama.model", "gemma4:e2b")).thenReturn("llama3");
        when(systemConfigService.getConfigOrDefault("llm.openai.apiKey", "")).thenReturn("test-api-key");
        when(systemConfigService.getConfigOrDefault("llm.openai.baseUrl", "https://api.openai.com/v1"))
                .thenReturn("https://test-api.com/v1");
        when(systemConfigService.getConfigOrDefault("llm.openai.model", "gpt-3.5-turbo")).thenReturn("gpt-4");
        when(systemConfigService.getConfigOrDefault("chunker.outline.size", "1000")).thenReturn("2000");
        when(systemConfigService.getConfigOrDefault("chunker.outline.overlap", "100")).thenReturn("200");
        when(systemConfigService.getConfigOrDefault("chunker.content.size", "500")).thenReturn("1000");
        when(systemConfigService.getConfigOrDefault("chunker.content.overlap", "50")).thenReturn("100");

        LLMConfigDTO config = llmConfigService.getLLMConfig();

        assertNotNull(config);
        assertEquals("ollama", config.getLlmProvider());
        assertEquals(10, config.getLlmParallelCount());
        assertEquals("http://test-ollama:11434", config.getOllamaBaseUrl());
        assertEquals("llama3", config.getOllamaModel());
        assertEquals("test-api-key", config.getOpenaiApiKey());
        assertEquals("https://test-api.com/v1", config.getOpenaiBaseUrl());
        assertEquals("gpt-4", config.getOpenaiModel());
        assertEquals(2000, config.getChunkerOutlineSize());
        assertEquals(200, config.getChunkerOutlineOverlap());
        assertEquals(1000, config.getChunkerContentSize());
        assertEquals(100, config.getChunkerContentOverlap());
    }

    @Test
    void testGetLLMConfigWithDefaults() {
        when(systemConfigService.getConfigOrDefault(anyString(), anyString()))
                .thenAnswer(invocation -> invocation.getArgument(1));

        LLMConfigDTO config = llmConfigService.getLLMConfig();

        assertNotNull(config);
        assertEquals("openai", config.getLlmProvider());
        assertEquals("http://localhost:11434", config.getOllamaBaseUrl());
        assertEquals("gemma4:e2b", config.getOllamaModel());
        assertEquals("", config.getOpenaiApiKey());
        assertEquals("https://api.openai.com/v1", config.getOpenaiBaseUrl());
        assertEquals("gpt-3.5-turbo", config.getOpenaiModel());
        assertEquals(1000, config.getChunkerOutlineSize());
        assertEquals(100, config.getChunkerOutlineOverlap());
        assertEquals(500, config.getChunkerContentSize());
        assertEquals(50, config.getChunkerContentOverlap());
    }

    @Test
    void testUpdateLLMConfig() {
        LLMConfigDTO configDTO = new LLMConfigDTO(
                "ollama",
                5,
                "http://new-ollama:11434",
                "llama3",
                "new-api-key",
                "https://new-api.com/v1",
                "gpt-4",
                3000,
                300,
                1500,
                150);

        llmConfigService.updateLLMConfig(configDTO);

        verify(systemConfigService, times(1)).updateConfigs(any());
    }

    @Test
    void testGetLlmProvider() {
        when(systemConfigService.getConfigOrDefault("llm.provider", "openai")).thenReturn("ollama");

        String provider = llmConfigService.getLlmProvider();

        assertEquals("ollama", provider);
    }

    @Test
    void testGetOllamaBaseUrl() {
        when(systemConfigService.getConfigOrDefault("llm.ollama.baseUrl", "http://localhost:11434"))
                .thenReturn("http://custom-ollama:11434");

        String baseUrl = llmConfigService.getOllamaBaseUrl();

        assertEquals("http://custom-ollama:11434", baseUrl);
    }

    @Test
    void testGetOllamaModel() {
        when(systemConfigService.getConfigOrDefault("llm.ollama.model", "gemma4:e2b")).thenReturn("mistral");

        String model = llmConfigService.getOllamaModel();

        assertEquals("mistral", model);
    }

    @Test
    void testGetOpenaiApiKey() {
        when(systemConfigService.getConfigOrDefault("llm.openai.apiKey", "")).thenReturn("test-key-123");

        String apiKey = llmConfigService.getOpenaiApiKey();

        assertEquals("test-key-123", apiKey);
    }

    @Test
    void testGetOpenaiBaseUrl() {
        when(systemConfigService.getConfigOrDefault("llm.openai.baseUrl", "https://api.openai.com/v1"))
                .thenReturn("https://custom-api.com/v1");

        String baseUrl = llmConfigService.getOpenaiBaseUrl();

        assertEquals("https://custom-api.com/v1", baseUrl);
    }

    @Test
    void testGetOpenaiModel() {
        when(systemConfigService.getConfigOrDefault("llm.openai.model", "gpt-3.5-turbo")).thenReturn("gpt-4-turbo");

        String model = llmConfigService.getOpenaiModel();

        assertEquals("gpt-4-turbo", model);
    }

    @Test
    void testGetChunkerOutlineSize() {
        when(systemConfigService.getConfigOrDefault("chunker.outline.size", "1000")).thenReturn("2500");

        Integer size = llmConfigService.getChunkerOutlineSize();

        assertEquals(2500, size);
    }

    @Test
    void testGetChunkerOutlineSizeWithInvalidNumber() {
        when(systemConfigService.getConfigOrDefault("chunker.outline.size", "1000")).thenReturn("invalid");

        Integer size = llmConfigService.getChunkerOutlineSize();

        assertEquals(1000, size);
    }

    @Test
    void testGetChunkerOutlineOverlap() {
        when(systemConfigService.getConfigOrDefault("chunker.outline.overlap", "100")).thenReturn("250");

        Integer overlap = llmConfigService.getChunkerOutlineOverlap();

        assertEquals(250, overlap);
    }

    @Test
    void testGetChunkerOutlineOverlapWithInvalidNumber() {
        when(systemConfigService.getConfigOrDefault("chunker.outline.overlap", "100")).thenReturn("invalid");

        Integer overlap = llmConfigService.getChunkerOutlineOverlap();

        assertEquals(100, overlap);
    }

    @Test
    void testGetChunkerContentSize() {
        when(systemConfigService.getConfigOrDefault("chunker.content.size", "500")).thenReturn("1200");

        Integer size = llmConfigService.getChunkerContentSize();

        assertEquals(1200, size);
    }

    @Test
    void testGetChunkerContentSizeWithInvalidNumber() {
        when(systemConfigService.getConfigOrDefault("chunker.content.size", "500")).thenReturn("invalid");

        Integer size = llmConfigService.getChunkerContentSize();

        assertEquals(500, size);
    }

    @Test
    void testGetChunkerContentOverlap() {
        when(systemConfigService.getConfigOrDefault("chunker.content.overlap", "50")).thenReturn("120");

        Integer overlap = llmConfigService.getChunkerContentOverlap();

        assertEquals(120, overlap);
    }

    @Test
    void testGetChunkerContentOverlapWithInvalidNumber() {
        when(systemConfigService.getConfigOrDefault("chunker.content.overlap", "50")).thenReturn("invalid");

        Integer overlap = llmConfigService.getChunkerContentOverlap();

        assertEquals(50, overlap);
    }
}
