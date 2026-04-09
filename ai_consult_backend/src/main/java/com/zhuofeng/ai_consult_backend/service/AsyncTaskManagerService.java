package com.zhuofeng.ai_consult_backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.model.DocumentProcessTask;
import com.zhuofeng.ai_consult_backend.repository.DocumentProcessTaskRepository;
import com.zhuofeng.ai_consult_backend.service.workflow.DocumentCleanupWorkflowService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class AsyncTaskManagerService {

    private final DocumentCleanupWorkflowService workflowService;
    private final DocumentProcessTaskRepository taskRepository;
    private final ObjectMapper objectMapper;

    @Value("${document.cleanup.output.dir:./cleaned_documents}")
    private String outputDirectory;

    @Value("${document.cleanup.upload-to-public-knowledge:true}")
    private boolean uploadToPublicKnowledge;

    @Autowired
    public AsyncTaskManagerService(
            DocumentCleanupWorkflowService workflowService,
            DocumentProcessTaskRepository taskRepository,
            ObjectMapper objectMapper) {
        this.workflowService = workflowService;
        this.taskRepository = taskRepository;
        this.objectMapper = objectMapper;
    }

    public DocumentProcessTask createPendingTask(String filePath, String originalFileName, Long createdBy) {
        log.info("创建待处理任务，文件路径: {}, 原始文件名: {}, 创建者: {}", filePath, originalFileName, createdBy);

        File file = new File(filePath);
        DocumentProcessTask task = new DocumentProcessTask();
        task.setTaskId(UUID.randomUUID().toString());
        task.setFileName(originalFileName);
        task.setFilePath(filePath);
        task.setFileSize(file.length());
        task.setFileType(getFileExtension(originalFileName));
        task.setStatus("pending");
        task.setProgress(0);
        task.setCreatedBy(createdBy);

        return taskRepository.save(task);
    }

    @Async("documentProcessExecutor")
    public void startProcessing(String taskId) {
        log.info("开始处理任务，任务ID: {}", taskId);

        taskRepository.findByTaskId(taskId).ifPresent(task -> {
            task.setStatus("processing");
            task.setUpdatedAt(LocalDateTime.now());
            taskRepository.save(task);

            try {
                workflowService.startCleanupWorkflow(taskId, task.getFilePath(), task.getFileName()).block();
                log.info("文档处理任务完成，任务ID: {}", taskId);
            } catch (Exception e) {
                log.error("文档处理任务执行失败，任务ID: {}", taskId, e);
                task.setStatus("failed");
                task.setErrorMessage(e.getMessage());
                task.setUpdatedAt(LocalDateTime.now());
                taskRepository.save(task);
            }
        });
    }

    @Async("documentProcessExecutor")
    public void uploadToDify(String taskId) {
        log.info("开始上传任务到Dify，任务ID: {}", taskId);

        taskRepository.findByTaskId(taskId).ifPresent(task -> {
            task.setStatus("uploading_to_dify");
            task.setUpdatedAt(LocalDateTime.now());
            taskRepository.save(task);

            try {
                workflowService.uploadToDify(taskId).block();
                log.info("上传任务到Dify完成，任务ID: {}", taskId);
            } catch (Exception e) {
                log.error("上传任务到Dify失败，任务ID: {}", taskId, e);
                task.setStatus("failed");
                task.setErrorMessage("Dify上传失败: " + e.getMessage());
                task.setUpdatedAt(LocalDateTime.now());
                taskRepository.save(task);
            }
        });
    }

    public Map<String, Object> getTaskContent(String taskId) {
        return taskRepository.findByTaskId(taskId).map(task -> {
            Map<String, Object> content = new HashMap<>();
            content.put("taskId", task.getTaskId());
            content.put("fileName", task.getFileName());
            content.put("status", task.getStatus());
            content.put("filePath", task.getFilePath());
            content.put("fileType", task.getFileType());

            Path outputDir = Paths.get(outputDirectory);
            String rawMarkdownPath = outputDir.resolve(taskId + "_raw.md").toString();
            String cleanedJsonPath = outputDir.resolve(taskId + "_cleaned.json").toString();

            String rawMarkdown = null;
            String cleanedContent = null;

            try {
                File rawFile = new File(rawMarkdownPath);
                if (rawFile.exists()) {
                    rawMarkdown = Files.readString(rawFile.toPath());
                }
            } catch (IOException e) {
                log.warn("读取原始Markdown失败: {}", rawMarkdownPath, e);
            }

            try {
                File cleanedFile = new File(cleanedJsonPath);
                if (cleanedFile.exists()) {
                    cleanedContent = Files.readString(cleanedFile.toPath());
                }
            } catch (IOException e) {
                log.warn("读取清洗内容失败: {}", cleanedJsonPath, e);
            }

            content.put("rawMarkdown", rawMarkdown);
            content.put("cleanedContent", cleanedContent);

            return content;
        }).orElse(null);
    }

    public DocumentProcessTask getTaskStatus(String taskId) {
        return workflowService.getTaskStatus(taskId);
    }

    public List<DocumentProcessTask> getAllTasks() {
        return taskRepository.findAll();
    }

    public List<DocumentProcessTask> getTasksByStatus(String status) {
        return taskRepository.findByStatus(status);
    }

    public List<DocumentProcessTask> getTasksByCreatedBy(Long createdBy) {
        return taskRepository.findByCreatedBy(createdBy);
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
    }
}
