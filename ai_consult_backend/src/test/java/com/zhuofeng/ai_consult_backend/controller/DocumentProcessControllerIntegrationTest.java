package com.zhuofeng.ai_consult_backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.common.BaseIntegrationTest;
import com.zhuofeng.ai_consult_backend.dto.LLMConfigDTO;
import com.zhuofeng.ai_consult_backend.model.DocumentProcessTask;
import com.zhuofeng.ai_consult_backend.repository.DocumentProcessTaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WithMockUser(username = "testuser", roles = "ADMIN")
public class DocumentProcessControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private DocumentProcessTaskRepository taskRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    public void setUp() {
        taskRepository.deleteAll();
    }

    @Test
    void testUploadDocument() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            "test content".getBytes()
        );

        MvcResult result = mockMvc.perform(multipart(getApiEndpoint("/v1/document-process/upload"))
                .file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();

        String content = result.getResponse().getContentAsString();
        assertTrue(content.contains("test.pdf"));
    }

    @Test
    void testUploadEmptyFile() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            new byte[0]
        );

        mockMvc.perform(multipart(getApiEndpoint("/v1/document-process/upload"))
                .file(file))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testGetTaskStatus() throws Exception {
        DocumentProcessTask task = new DocumentProcessTask();
        task.setTaskId("test-task-id");
        task.setFileName("test.pdf");
        task.setFilePath("/path/to/test.pdf");
        task.setStatus("pending");
        task.setProgress(0);
        taskRepository.save(task);

        mockMvc.perform(get(getApiEndpoint("/v1/document-process/tasks/test-task-id")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.taskId").value("test-task-id"))
                .andExpect(jsonPath("$.data.fileName").value("test.pdf"))
                .andExpect(jsonPath("$.data.status").value("pending"));
    }

    @Test
    void testGetTaskStatusNotFound() throws Exception {
        mockMvc.perform(get(getApiEndpoint("/v1/document-process/tasks/nonexistent-task-id")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void testGetTasks() throws Exception {
        DocumentProcessTask task1 = new DocumentProcessTask();
        task1.setTaskId("task-1");
        task1.setFileName("test1.pdf");
        task1.setFilePath("/path/to/test1.pdf");
        task1.setStatus("completed");
        task1.setProgress(100);
        taskRepository.save(task1);

        DocumentProcessTask task2 = new DocumentProcessTask();
        task2.setTaskId("task-2");
        task2.setFileName("test2.pdf");
        task2.setFilePath("/path/to/test2.pdf");
        task2.setStatus("processing");
        task2.setProgress(50);
        taskRepository.save(task2);

        mockMvc.perform(get(getApiEndpoint("/v1/document-process/tasks")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void testGetTasksByStatus() throws Exception {
        DocumentProcessTask task1 = new DocumentProcessTask();
        task1.setTaskId("task-1");
        task1.setFileName("test1.pdf");
        task1.setFilePath("/path/to/test1.pdf");
        task1.setStatus("completed");
        task1.setProgress(100);
        taskRepository.save(task1);

        DocumentProcessTask task2 = new DocumentProcessTask();
        task2.setTaskId("task-2");
        task2.setFileName("test2.pdf");
        task2.setFilePath("/path/to/test2.pdf");
        task2.setStatus("processing");
        task2.setProgress(50);
        taskRepository.save(task2);

        mockMvc.perform(get(getApiEndpoint("/v1/document-process/tasks"))
                .param("status", "completed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].taskId").value("task-1"));
    }

    @Test
    void testGetLLMConfig() throws Exception {
        mockMvc.perform(get(getApiEndpoint("/v1/document-process/llm-config")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").exists());
    }

    @Test
    void testUpdateLLMConfig() throws Exception {
        LLMConfigDTO configDTO = new LLMConfigDTO(
            "ollama",
            5,
            "http://localhost:11434",
            "llama3",
            "test-api-key",
            "https://api.openai.com/v1",
            "gpt-4",
            2000,
            200,
            1000,
            100
        );

        mockMvc.perform(put(getApiEndpoint("/v1/document-process/llm-config"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(configDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }
}
