package com.zhuofeng.ai_consult_backend.service.workflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.model.DocumentProcessTask;
import com.zhuofeng.ai_consult_backend.repository.DocumentProcessTaskRepository;
import com.zhuofeng.ai_consult_backend.service.DifyService;
import com.zhuofeng.ai_consult_backend.service.converter.DocumentConverterService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class DocumentCleanupWorkflowService {

    private final DocumentConverterService documentConverterService;
    private final OutlineGeneratorService outlineGeneratorService;
    private final ContentCleanerService contentCleanerService;
    private final DocumentProcessTaskRepository taskRepository;
    private final ObjectMapper objectMapper;
    private final DifyService difyService;

    @Value("${document.cleanup.output.dir:./cleaned_documents}")
    private String outputDirectory;

    @Value("${document.cleanup.auto-upload-to-dify:false}")
    private boolean autoUploadToDify;

    @Value("${document.cleanup.upload-to-public-knowledge:true}")
    private boolean uploadToPublicKnowledge;

    @Autowired
    public DocumentCleanupWorkflowService(
            DocumentConverterService documentConverterService,
            OutlineGeneratorService outlineGeneratorService,
            ContentCleanerService contentCleanerService,
            DocumentProcessTaskRepository taskRepository,
            ObjectMapper objectMapper,
            DifyService difyService) {
        this.documentConverterService = documentConverterService;
        this.outlineGeneratorService = outlineGeneratorService;
        this.contentCleanerService = contentCleanerService;
        this.taskRepository = taskRepository;
        this.objectMapper = objectMapper;
        this.difyService = difyService;
    }

    public Mono<String> startCleanupWorkflow(String filePath, String originalFileName, Long createdBy) {
        String taskId = UUID.randomUUID().toString();
        log.info("启动文档清洗工作流，任务ID: {}, 文件路径: {}, 原始文件名: {}", taskId, filePath, originalFileName);

        return Mono.fromCallable(() -> createInitialTask(taskId, filePath, originalFileName, createdBy))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(task -> executeWorkflow(taskId, filePath))
                .doOnError(e -> handleError(taskId, e))
                .thenReturn(taskId);
    }

    private DocumentProcessTask createInitialTask(String taskId, String filePath, String originalFileName, Long createdBy) {
        File file = new File(filePath);
        DocumentProcessTask task = new DocumentProcessTask();
        task.setTaskId(taskId);
        task.setFileName(originalFileName != null ? originalFileName : file.getName());
        task.setFilePath(filePath);
        task.setFileSize(file.length());
        task.setFileType(getFileExtension(originalFileName != null ? originalFileName : file.getName()));
        task.setStatus("converting");
        task.setProgress(0);
        task.setCreatedBy(createdBy);
        return taskRepository.save(task);
    }

    private Mono<Void> executeWorkflow(String taskId, String filePath) {
        return Mono.defer(() -> {
            try {
                String markdown = documentConverterService.convertToMarkdown(filePath);
                updateTaskStatus(taskId, "saving_raw", 10);
                
                String rawMarkdownPath = saveRawMarkdown(taskId, markdown);
                updateTaskStatus(taskId, "generating_outline", 20);
                
                return outlineGeneratorService.generateOutline(markdown)
                        .flatMap(outline -> Mono.fromCallable(() -> {
                            updateTaskStatus(taskId, "saving_outline", 40);
                            return saveOutline(taskId, outline);
                        }).subscribeOn(Schedulers.boundedElastic())
                                .flatMap(outlinePath -> {
                                    updateTaskStatus(taskId, "cleaning_content", 50);
                                    return contentCleanerService.cleanContent(markdown, outline)
                                            .flatMap(cleanedContent -> Mono.fromCallable(() -> {
                                                updateTaskStatus(taskId, "saving_cleaned", 80);
                                                return saveCleanedContent(taskId, cleanedContent);
                                            }).subscribeOn(Schedulers.boundedElastic())
                                                    .flatMap(cleanedPath -> {
                                                        updateTaskStatus(taskId, "completed", 100);
                                                        return saveTaskResult(taskId, rawMarkdownPath, outlinePath, cleanedPath);
                                                    }));
                                }));
            } catch (Exception e) {
                return Mono.error(e);
            }
        });
    }

    private String saveRawMarkdown(String taskId, String markdown) throws IOException {
        ensureOutputDirectoryExists();
        String fileName = taskId + "_raw.md";
        Path filePath = Paths.get(outputDirectory, fileName);
        Files.writeString(filePath, markdown);
        log.info("原始Markdown已保存: {}", filePath);
        return filePath.toString();
    }

    private String saveOutline(String taskId, String outline) throws IOException {
        ensureOutputDirectoryExists();
        String fileName = taskId + "_outline.md";
        Path filePath = Paths.get(outputDirectory, fileName);
        Files.writeString(filePath, outline);
        log.info("大纲已保存: {}", filePath);
        return filePath.toString();
    }

    private String saveCleanedContent(String taskId, Map<String, Object> cleanedContent) throws IOException {
        ensureOutputDirectoryExists();
        String fileName = taskId + "_cleaned.json";
        Path filePath = Paths.get(outputDirectory, fileName);
        String jsonContent = objectMapper.writeValueAsString(cleanedContent);
        Files.writeString(filePath, jsonContent);
        log.info("清洗结果已保存: {}", filePath);
        return filePath.toString();
    }

    private Mono<Void> saveTaskResult(String taskId, String rawMarkdownPath, String outlinePath, String cleanedPath) {
        return Mono.fromCallable(() -> {
            Map<String, Object> resultData = new HashMap<>();
            resultData.put("rawMarkdownPath", rawMarkdownPath);
            resultData.put("outlinePath", outlinePath);
            resultData.put("cleanedContentPath", cleanedPath);
            
            DocumentProcessTask task = taskRepository.findByTaskId(taskId)
                    .orElseThrow(() -> new RuntimeException("Task not found: " + taskId));
            
            if (autoUploadToDify) {
                try {
                    log.info("自动上传清洗结果到 Dify，任务ID: {}", taskId);
                    updateTaskStatus(taskId, "uploading_to_dify", 90);
                    
                    File cleanedFile = new File(cleanedPath);
                    if (cleanedFile.exists()) {
                        String documentId = difyService.uploadDocument(
                                cleanedFile,
                                task.getFileName() + "_cleaned.json",
                                uploadToPublicKnowledge
                        ).block();
                        
                        resultData.put("difyDocumentId", documentId);
                        resultData.put("difyUploadStatus", "success");
                        resultData.put("knowledgeBase", uploadToPublicKnowledge ? "public" : "private");
                        log.info("文档已上传到 Dify，文档ID: {}, 任务ID: {}", documentId, taskId);
                    }
                } catch (Exception e) {
                    log.error("上传到 Dify 失败，任务ID: {}", taskId, e);
                    resultData.put("difyUploadStatus", "failed");
                    resultData.put("difyErrorMessage", e.getMessage());
                }
            }
            
            task.setResultData(objectMapper.writeValueAsString(resultData));
            taskRepository.save(task);
            log.info("任务结果已保存，任务ID: {}", taskId);
            return null;
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    private void updateTaskStatus(String taskId, String status, int progress) {
        taskRepository.findByTaskId(taskId).ifPresent(task -> {
            task.setStatus(status);
            task.setProgress(progress);
            task.setUpdatedAt(LocalDateTime.now());
            taskRepository.save(task);
            log.info("任务状态更新: 任务ID={}, 状态={}, 进度={}%", taskId, status, progress);
        });
    }

    private void handleError(String taskId, Throwable e) {
        log.error("工作流执行失败，任务ID: {}", taskId, e);
        taskRepository.findByTaskId(taskId).ifPresent(task -> {
            task.setStatus("failed");
            task.setErrorMessage(e.getMessage());
            task.setUpdatedAt(LocalDateTime.now());
            taskRepository.save(task);
        });
    }

    private void ensureOutputDirectoryExists() throws IOException {
        Path dir = Paths.get(outputDirectory);
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
            log.info("创建输出目录: {}", outputDirectory);
        }
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
    }

    public DocumentProcessTask getTaskStatus(String taskId) {
        return taskRepository.findByTaskId(taskId).orElse(null);
    }
}
