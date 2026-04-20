package com.zhuofeng.ai_consult_backend.service.workflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.model.DocumentProcessTask;
import com.zhuofeng.ai_consult_backend.repository.DocumentProcessTaskRepository;
import com.zhuofeng.ai_consult_backend.service.DifyService;
import com.zhuofeng.ai_consult_backend.service.TaskStatusService;
import com.zhuofeng.ai_consult_backend.service.chunker.JsonToTextChunkerService;
import com.zhuofeng.ai_consult_backend.service.converter.DocumentConverterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DocumentCleanupWorkflowServiceTest {

    @Mock
    private DocumentConverterService documentConverterService;

    @Mock
    private OutlineGeneratorService outlineGeneratorService;

    @Mock
    private ContentCleanerService contentCleanerService;

    @Mock
    private TableDataCleanerService tableDataCleanerService;

    @Mock
    private DocumentProcessTaskRepository taskRepository;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private DifyService difyService;

    @Mock
    private JsonToTextChunkerService jsonToTextChunkerService;

    @Mock
    private TaskStatusService taskStatusService;

    private DocumentCleanupWorkflowService workflowService;

    @BeforeEach
    void setUp() {
        workflowService = new DocumentCleanupWorkflowService(
            documentConverterService,
            outlineGeneratorService,
            contentCleanerService,
            tableDataCleanerService,
            taskRepository,
            objectMapper,
            difyService,
            jsonToTextChunkerService,
            taskStatusService
        );
    }

    @Test
    void testGetTaskStatus() {
        String taskId = "test-task-id";
        DocumentProcessTask task = new DocumentProcessTask();
        task.setTaskId(taskId);
        task.setFileName("test.pdf");
        
        when(taskRepository.findByTaskId(taskId)).thenReturn(Optional.of(task));
        
        DocumentProcessTask result = workflowService.getTaskStatus(taskId);
        
        assertNotNull(result);
        assertEquals(taskId, result.getTaskId());
        assertEquals("test.pdf", result.getFileName());
    }

    @Test
    void testGetTaskStatusNotFound() {
        String taskId = "nonexistent-task-id";
        
        when(taskRepository.findByTaskId(taskId)).thenReturn(Optional.empty());
        
        DocumentProcessTask result = workflowService.getTaskStatus(taskId);
        
        assertNull(result);
    }

    @Test
    void testDocumentCleanupWorkflowServiceInitialization() {
        assertNotNull(workflowService);
    }
}
