package com.zhuofeng.ai_consult_backend.service.workflow;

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
public class OutlineGeneratorServiceTest {

    @Mock
    private TextChunkerService textChunkerService;

    @Mock
    private LLMClientFactory llmClientFactory;

    @Mock
    private LLMClient llmClient;

    private OutlineGeneratorService outlineGeneratorService;

    @BeforeEach
    void setUp() {
        when(llmClientFactory.getCurrentLLMClient()).thenReturn(llmClient);
        outlineGeneratorService = new OutlineGeneratorService(textChunkerService, llmClientFactory);
    }

    @Test
    void testOutlineGeneratorServiceInitialization() {
        assertNotNull(outlineGeneratorService);
    }
}
