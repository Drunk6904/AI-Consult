package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.model.DocumentProcessTask;
import com.zhuofeng.ai_consult_backend.repository.DocumentProcessTaskRepository;
import com.zhuofeng.ai_consult_backend.service.workflow.DocumentCleanupWorkflowService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class AsyncTaskManagerService {

    private final DocumentCleanupWorkflowService workflowService;
    private final DocumentProcessTaskRepository taskRepository;

    @Autowired
    public AsyncTaskManagerService(
            DocumentCleanupWorkflowService workflowService,
            DocumentProcessTaskRepository taskRepository) {
        this.workflowService = workflowService;
        this.taskRepository = taskRepository;
    }

    @Async("documentProcessExecutor")
    public void submitTaskAsync(String filePath, String originalFileName, Long createdBy) {
        log.info("异步提交文档清洗任务，文件路径: {}, 原始文件名: {}, 创建者: {}", filePath, originalFileName, createdBy);
        try {
            workflowService.startCleanupWorkflow(filePath, originalFileName, createdBy).block();
            log.info("文档清洗任务完成，文件路径: {}", filePath);
        } catch (Exception e) {
            log.error("文档清洗任务执行失败，文件路径: {}", filePath, e);
        }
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
}
