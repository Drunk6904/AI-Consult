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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.zhuofeng.ai_consult_backend.service.chunker.JsonToTextChunkerService;

@Slf4j
@Service
public class AsyncTaskManagerService {

    private final DocumentCleanupWorkflowService workflowService;
    private final DocumentProcessTaskRepository taskRepository;
    private final ObjectMapper objectMapper;
    private final DifyService difyService;
    private final JsonToTextChunkerService jsonToTextChunkerService;

    @Value("${document.cleanup.output.dir:./cleaned_documents}")
    private String outputDirectory;

    @Value("${document.cleanup.upload-to-public-knowledge:true}")
    private boolean uploadToPublicKnowledge;

    @Autowired
    public AsyncTaskManagerService(
            DocumentCleanupWorkflowService workflowService,
            DocumentProcessTaskRepository taskRepository,
            ObjectMapper objectMapper,
            DifyService difyService,
            JsonToTextChunkerService jsonToTextChunkerService) {
        this.workflowService = workflowService;
        this.taskRepository = taskRepository;
        this.objectMapper = objectMapper;
        this.difyService = difyService;
        this.jsonToTextChunkerService = jsonToTextChunkerService;
    }

    public DocumentProcessTask createPendingTask(String filePath, String originalFileName, Long createdBy,
                                                    String knowledgeBaseId, String knowledgeBaseName) {
        log.info("创建待处理任务，文件路径: {}, 原始文件名: {}, 创建者: {}, 目标知识库: {}", 
                filePath, originalFileName, createdBy, knowledgeBaseName);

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
        task.setTargetKnowledgeBaseId(knowledgeBaseId);
        task.setTargetKnowledgeBaseName(knowledgeBaseName);

        DocumentProcessTask savedTask = taskRepository.save(task);
        log.info("任务已保存到数据库，任务ID: {}, 数据库ID: {}", savedTask.getTaskId(), savedTask.getId());
        return savedTask;
    }

    public DocumentProcessTask createPendingTask(String filePath, String originalFileName, Long createdBy) {
        return createPendingTask(filePath, originalFileName, createdBy, null, null);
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
    public void uploadToDify(String taskId, String knowledgeBaseId, String knowledgeBaseName) {
        log.info("开始上传任务到Dify，任务ID: {}, 目标知识库: {}", taskId, knowledgeBaseName);

        taskRepository.findByTaskId(taskId).ifPresent(task -> {
            task.setStatus("uploading_to_dify");
            if (knowledgeBaseId != null) {
                task.setTargetKnowledgeBaseId(knowledgeBaseId);
                task.setTargetKnowledgeBaseName(knowledgeBaseName);
            }
            task.setUpdatedAt(LocalDateTime.now());
            taskRepository.save(task);

            try {
                String targetKbId = task.getTargetKnowledgeBaseId();
                if (targetKbId == null || targetKbId.isEmpty()) {
                    throw new RuntimeException("未指定目标知识库");
                }
                
                // 如果已经上传过，先删除旧的Dify文档
                if (task.getDifyDocumentId() != null && !task.getDifyDocumentId().isEmpty()) {
                    log.info("检测到已上传的Dify文档，先删除旧文档: {}", task.getDifyDocumentId());
                    try {
                        Boolean deleted = workflowService.deleteDifyDocument(
                            task.getDifyDocumentId(), 
                            targetKbId
                        ).block();
                        if (deleted != null && deleted) {
                            log.info("成功删除旧的Dify文档: {}", task.getDifyDocumentId());
                        } else {
                            log.warn("删除旧的Dify文档失败或文档不存在: {}", task.getDifyDocumentId());
                        }
                    } catch (Exception e) {
                        log.warn("删除旧的Dify文档时发生错误，继续上传新文档: {}", e.getMessage());
                    }
                    // 清空旧的文档ID
                    task.setDifyDocumentId(null);
                    taskRepository.save(task);
                }
                
                String documentId = workflowService.uploadToDify(taskId, targetKbId).block();
                
                // 保存新的Dify文档ID
                task.setDifyDocumentId(documentId);
                task.setStatus("dify_uploaded");
                task.setUpdatedAt(LocalDateTime.now());
                taskRepository.save(task);
                
                log.info("上传任务到Dify完成，任务ID: {}, 文档ID: {}", taskId, documentId);
            } catch (Exception e) {
                log.error("上传任务到Dify失败，任务ID: {}", taskId, e);
                task.setStatus("failed");
                task.setErrorMessage("Dify上传失败: " + e.getMessage());
                task.setUpdatedAt(LocalDateTime.now());
                taskRepository.save(task);
            }
        });
    }

    public void uploadToDify(String taskId) {
        uploadToDify(taskId, null, null);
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
        log.info("查询任务状态: {}", status);
        if (status != null && status.contains(",")) {
            String[] statuses = status.split(",");
            List<DocumentProcessTask> result = new ArrayList<>();
            for (String s : statuses) {
                List<DocumentProcessTask> tasks = taskRepository.findByStatus(s.trim());
                log.info("状态 {} 查询到 {} 条记录", s.trim(), tasks.size());
                result.addAll(tasks);
            }
            log.info("总共查询到 {} 条记录", result.size());
            return result;
        }
        List<DocumentProcessTask> tasks = taskRepository.findByStatus(status);
        log.info("查询到 {} 条记录", tasks.size());
        return tasks;
    }

    public List<DocumentProcessTask> getTasksByCreatedBy(Long createdBy) {
        return taskRepository.findByCreatedBy(createdBy);
    }

    public boolean deleteTask(String taskId) {
        log.info("删除任务，任务ID: {}", taskId);
        return taskRepository.findByTaskId(taskId).map(task -> {
            try {
                if (task.getFilePath() != null) {
                    File file = new File(task.getFilePath());
                    if (file.exists()) {
                        Files.delete(file.toPath());
                        log.info("已删除文件: {}", task.getFilePath());
                    }
                }
                Path outputDir = Paths.get(outputDirectory);
                String rawMarkdownPath = outputDir.resolve(taskId + "_raw.md").toString();
                String cleanedJsonPath = outputDir.resolve(taskId + "_cleaned.json").toString();
                
                File rawFile = new File(rawMarkdownPath);
                if (rawFile.exists()) {
                    Files.delete(rawFile.toPath());
                    log.info("已删除原始Markdown文件: {}", rawMarkdownPath);
                }
                
                File cleanedFile = new File(cleanedJsonPath);
                if (cleanedFile.exists()) {
                    Files.delete(cleanedFile.toPath());
                    log.info("已删除清洗内容文件: {}", cleanedJsonPath);
                }
                
                taskRepository.delete(task);
                log.info("任务已删除，任务ID: {}", taskId);
                return true;
            } catch (IOException e) {
                log.error("删除任务文件失败，任务ID: {}", taskId, e);
                taskRepository.delete(task);
                return true;
            }
        }).orElse(false);
    }

    public Map<String, Object> deleteTasks(List<String> taskIds) {
        log.info("批量删除任务，任务数量: {}", taskIds.size());
        int successCount = 0;
        int failCount = 0;
        List<String> failedTaskIds = new ArrayList<>();
        
        for (String taskId : taskIds) {
            boolean deleted = deleteTask(taskId);
            if (deleted) {
                successCount++;
            } else {
                failCount++;
                failedTaskIds.add(taskId);
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("total", taskIds.size());
        result.put("successCount", successCount);
        result.put("failCount", failCount);
        result.put("failedTaskIds", failedTaskIds);
        
        log.info("批量删除完成，成功: {}, 失败: {}", successCount, failCount);
        return result;
    }

    @Async("documentProcessExecutor")
    public void startBatchProcessing(List<String> taskIds) {
        log.info("开始批量处理任务队列，任务数量: {}", taskIds.size());
        
        for (int i = 0; i < taskIds.size(); i++) {
            String taskId = taskIds.get(i);
            log.info("处理队列中的任务 [{}/{}]: {}", i + 1, taskIds.size(), taskId);
            
            taskRepository.findByTaskId(taskId).ifPresent(task -> {
                if (!"pending".equals(task.getStatus()) && !"failed".equals(task.getStatus())) {
                    log.info("任务 {} 状态为 {}，跳过处理", taskId, task.getStatus());
                    return;
                }
                
                task.setStatus("queued");
                task.setProgress(0);
                task.setUpdatedAt(LocalDateTime.now());
                taskRepository.save(task);
            });
        }
        
        for (int i = 0; i < taskIds.size(); i++) {
            String taskId = taskIds.get(i);
            
            try {
                DocumentProcessTask task = taskRepository.findByTaskId(taskId).orElse(null);
                if (task == null) {
                    log.warn("任务不存在: {}", taskId);
                    continue;
                }
                
                if (!"queued".equals(task.getStatus())) {
                    log.info("任务 {} 状态为 {}，跳过处理", taskId, task.getStatus());
                    continue;
                }
                
                task.setStatus("processing");
                task.setProgress(0);
                task.setUpdatedAt(LocalDateTime.now());
                taskRepository.save(task);
                
                try {
                    workflowService.startCleanupWorkflow(taskId, task.getFilePath(), task.getFileName()).block();
                    log.info("任务处理完成 [{}/{}]: {}", i + 1, taskIds.size(), taskId);
                } catch (Exception e) {
                    log.error("任务处理失败 [{}/{}]: {}", i + 1, taskIds.size(), taskId, e);
                    task.setStatus("failed");
                    task.setErrorMessage(e.getMessage());
                    task.setUpdatedAt(LocalDateTime.now());
                    taskRepository.save(task);
                }
                
            } catch (Exception e) {
                log.error("处理任务时发生异常: {}", taskId, e);
            }
        }
        
        log.info("批量处理队列完成，共处理 {} 个任务", taskIds.size());
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
    }

    public DocumentProcessTask updateTask(String taskId, String fileName, String knowledgeBaseId, String knowledgeBaseName) {
        log.info("更新任务，任务ID: {}, 文件名: {}, 目标知识库: {}", taskId, fileName, knowledgeBaseName);
        return taskRepository.findByTaskId(taskId).map(task -> {
            if (!"pending".equals(task.getStatus())) {
                throw new RuntimeException("只能更新待处理状态的任务");
            }
            if (fileName != null && !fileName.isEmpty()) {
                task.setFileName(fileName);
            }
            if (knowledgeBaseId != null && !knowledgeBaseId.isEmpty()) {
                task.setTargetKnowledgeBaseId(knowledgeBaseId);
            }
            if (knowledgeBaseName != null && !knowledgeBaseName.isEmpty()) {
                task.setTargetKnowledgeBaseName(knowledgeBaseName);
            }
            task.setUpdatedAt(LocalDateTime.now());
            return taskRepository.save(task);
        }).orElse(null);
    }

    public Map<String, Long> getTaskStats() {
        Map<String, Long> stats = new HashMap<>();
        stats.put("total", taskRepository.count());
        stats.put("pending", (long) taskRepository.findByStatus("pending").size());
        stats.put("processing", (long) taskRepository.findByStatus("processing").size());
        stats.put("processed", (long) taskRepository.findByStatus("processed").size());
        stats.put("failed", (long) taskRepository.findByStatus("failed").size());
        return stats;
    }

    public DocumentProcessTask reuploadDocument(String taskId, String newFilePath, String newFileName) {
        log.info("重新上传文档，任务ID: {}, 新文件路径: {}, 新文件名: {}", taskId, newFilePath, newFileName);
        
        return taskRepository.findByTaskId(taskId).map(task -> {
            try {
                if (task.getFilePath() != null) {
                    File oldFile = new File(task.getFilePath());
                    if (oldFile.exists()) {
                        Files.delete(oldFile.toPath());
                        log.info("已删除旧文件: {}", task.getFilePath());
                    }
                }
                
                Path outputDir = Paths.get(outputDirectory);
                String rawMarkdownPath = outputDir.resolve(taskId + "_raw.md").toString();
                String cleanedJsonPath = outputDir.resolve(taskId + "_cleaned.json").toString();
                
                File rawFile = new File(rawMarkdownPath);
                if (rawFile.exists()) {
                    Files.delete(rawFile.toPath());
                    log.info("已删除原始Markdown文件: {}", rawMarkdownPath);
                }
                
                File cleanedFile = new File(cleanedJsonPath);
                if (cleanedFile.exists()) {
                    Files.delete(cleanedFile.toPath());
                    log.info("已删除清洗内容文件: {}", cleanedJsonPath);
                }
                
                File newFile = new File(newFilePath);
                task.setFileName(newFileName);
                task.setFilePath(newFilePath);
                task.setFileSize(newFile.length());
                task.setFileType(getFileExtension(newFileName));
                task.setStatus("pending");
                task.setProgress(0);
                task.setErrorMessage(null);
                task.setDifyDocumentId(null);
                task.setUpdatedAt(LocalDateTime.now());
                
                DocumentProcessTask updatedTask = taskRepository.save(task);
                log.info("文档重新上传成功，任务ID: {}", taskId);
                return updatedTask;
                
            } catch (IOException e) {
                log.error("重新上传文档失败，任务ID: {}", taskId, e);
                throw new RuntimeException("重新上传文档失败: " + e.getMessage());
            }
        }).orElse(null);
    }

    public Map<String, Object> checkDifyDocumentStatus(String documentId, String knowledgeBaseId) {
        log.info("检查Dify文档状态，文档ID: {}, 知识库ID: {}", documentId, knowledgeBaseId);
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            Map<String, Object> docDetail = difyService.getDocumentDetailByKnowledgeBaseId(documentId, knowledgeBaseId).block();
            
            if (docDetail != null && !docDetail.isEmpty()) {
                result.put("exists", true);
                result.put("document", docDetail);
                
                Map<String, Object> indexingStatus = difyService.getDocumentIndexingStatus(documentId, knowledgeBaseId).block();
                if (indexingStatus != null) {
                    result.put("indexingStatus", indexingStatus);
                }
                
                log.info("Dify文档存在，文档ID: {}", documentId);
            } else {
                result.put("exists", false);
                result.put("message", "Document not found in Dify");
                log.warn("Dify文档不存在，文档ID: {}", documentId);
            }
        } catch (Exception e) {
            log.error("检查Dify文档状态失败，文档ID: {}", documentId, e);
            result.put("exists", false);
            result.put("error", e.getMessage());
        }
        
        return result;
    }

    public boolean reprocessDifyDocument(String documentId, String knowledgeBaseId) {
        log.info("重新处理Dify文档，文档ID: {}, 知识库ID: {}", documentId, knowledgeBaseId);
        
        try {
            Boolean success = difyService.reprocessDocument(documentId, knowledgeBaseId).block();
            log.info("重新处理Dify文档结果: {}", success);
            return success != null && success;
        } catch (Exception e) {
            log.error("重新处理Dify文档失败，文档ID: {}", documentId, e);
            return false;
        }
    }

    public String reprocessJsonToTxt(String taskId) {
        log.info("重新处理JSON到TXT，任务ID: {}", taskId);
        
        return taskRepository.findByTaskId(taskId).map(task -> {
            try {
                String cleanedPath = outputDirectory + "/" + taskId + "_cleaned.json";
                File cleanedFile = new File(cleanedPath);
                
                if (!cleanedFile.exists()) {
                    throw new RuntimeException("清洗后的JSON文件不存在: " + cleanedPath);
                }
                
                String txtFilePath = jsonToTextChunkerService.convertJsonToTxt(cleanedFile);
                
                log.info("JSON重新处理为TXT完成，任务ID: {}, TXT文件: {}", taskId, txtFilePath);
                return txtFilePath;
                
            } catch (IOException e) {
                log.error("重新处理JSON到TXT失败，任务ID: {}", taskId, e);
                throw new RuntimeException("重新处理JSON到TXT失败: " + e.getMessage());
            }
        }).orElseThrow(() -> new RuntimeException("任务不存在: " + taskId));
    }
}
