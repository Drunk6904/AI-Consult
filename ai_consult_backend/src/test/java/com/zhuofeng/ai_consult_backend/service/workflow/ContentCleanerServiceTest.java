package com.zhuofeng.ai_consult_backend.service.workflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.service.chunker.TextChunkerService;
import com.zhuofeng.ai_consult_backend.service.llm.LLMClient;
import com.zhuofeng.ai_consult_backend.service.llm.LLMClientFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ContentCleanerServiceTest {

    @Mock
    private TextChunkerService textChunkerService;

    @Mock
    private LLMClientFactory llmClientFactory;

    @Mock
    private LLMClient llmClient;

    private ObjectMapper objectMapper;

    private ContentCleanerService contentCleanerService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        when(llmClientFactory.getCurrentLLMClient()).thenReturn(llmClient);
        contentCleanerService = new ContentCleanerService(textChunkerService, llmClientFactory, objectMapper);
    }

    @Test
    void testContentCleanerServiceInitialization() {
        assertNotNull(contentCleanerService);
    }
}
