package com.zhuofeng.ai_consult_backend.service.workflow;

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

public class OutlineGeneratorServiceTest {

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

    private OutlineGeneratorService outlineGeneratorService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(llmClientFactory.getCurrentLLMClient()).thenReturn(llmClient);
        when(llmConfigService.getLlmParallelCount()).thenReturn(5);
        when(promptLoaderService.getPrompt("outline_generator")).thenReturn("Test prompt");
        outlineGeneratorService = new OutlineGeneratorService(textChunkerService, llmClientFactory, llmConfigService,
                promptLoaderService);
    }

    @Test
    void testOutlineGeneratorServiceInitialization() {
        assertNotNull(outlineGeneratorService);
    }
}
