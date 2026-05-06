package com.zhuofeng.ai_consult_backend.service.workflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.service.chunker.TextChunkerService;
import com.zhuofeng.ai_consult_backend.service.llm.LLMClient;
import com.zhuofeng.ai_consult_backend.service.llm.LLMClientFactory;
import com.zhuofeng.ai_consult_backend.service.prompt.PromptLoaderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class ContentCleanerServiceTest {

    @Mock
    private TextChunkerService textChunkerService;

    @Mock
    private LLMClientFactory llmClientFactory;

    @Mock
    private LLMClient llmClient;

    @Mock
    private com.zhuofeng.ai_consult_backend.service.LLMConfigService llmConfigService;

    @Mock
    private PromptLoaderService promptLoaderService;

    private ObjectMapper objectMapper;

    private ContentCleanerService contentCleanerService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        objectMapper = new ObjectMapper();
        when(llmClientFactory.getCurrentLLMClient()).thenReturn(llmClient);
        when(llmConfigService.getLlmParallelCount()).thenReturn(5);
        when(promptLoaderService.getPrompt("content_cleaner")).thenReturn("Test prompt");
        contentCleanerService = new ContentCleanerService(textChunkerService, llmClientFactory, llmConfigService,
                objectMapper, promptLoaderService);
    }

    @Test
    void testContentCleanerServiceInitialization() {
        assertNotNull(contentCleanerService);
    }
}
