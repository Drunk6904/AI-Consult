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

    public Mono<String> startCleanupWorkflow(String taskId, String filePath, String originalFileName) {
        log.info("启动文档清洗工作流，任务ID: {}, 文件路径: {}", taskId, filePath);

        return Mono.defer(() -> {
            try {
                String markdown = documentConverterService.convertToMarkdown(filePath);
                updateTaskStatus(taskId, "saving_raw", 10, null);

                String rawMarkdownPath = saveRawMarkdown(taskId, markdown);
                updateTaskStatus(taskId, "generating_outline", 20, null);

                return outlineGeneratorService.generateOutline(markdown, progress -> {
                    int overallProgress = 20 + (int) (progress.getPercentage() * 0.2);
                    String message = String.format("正在生成大纲 (%d/%d)", progress.getCurrent(), progress.getTotal());
                    updateTaskStatus(taskId, "generating_outline", overallProgress, message);
                })
                        .flatMap(outline -> Mono.fromCallable(() -> {
                            updateTaskStatus(taskId, "saving_outline", 40, "大纲已生成");
                            return saveOutline(taskId, outline);
                        }).subscribeOn(Schedulers.boundedElastic())
                                .flatMap(outlinePath -> {
                                    updateTaskStatus(taskId, "cleaning_content", 50, null);
                                    return contentCleanerService.cleanContent(markdown, outline, progress -> {
                                        int overallProgress = 50 + (int) (progress.getPercentage() * 0.3);
                                        String message = String.format("正在清洗内容 (%d/%d)", progress.getCurrent(), progress.getTotal());
                                        updateTaskStatus(taskId, "cleaning_content", overallProgress, message);
                                    })
                                            .flatMap(cleanedContent -> Mono.fromCallable(() -> {
                                                updateTaskStatus(taskId, "saving_cleaned", 80, "内容已清洗");
                                                return saveCleanedContent(taskId, cleanedContent);
                                            }).subscribeOn(Schedulers.boundedElastic())
                                                    .flatMap(cleanedPath -> {
                                                        updateTaskStatus(taskId, "completed", 100, "处理完成");
                                                        return saveTaskResult(taskId, rawMarkdownPath, outlinePath,
                                                                cleanedPath, originalFileName);
                                                    }));
                                }));
            } catch (Exception e) {
                return Mono.error(e);
            }
        });
    }

    public Mono<String> uploadToDify(String taskId) {
        log.info("上传文档到Dify，任务ID: {}", taskId);

        return Mono.defer(() -> {
            DocumentProcessTask task = taskRepository.findByTaskId(taskId)
                    .orElseThrow(() -> new RuntimeException("Task not found: " + taskId));

            String cleanedPath = outputDirectory + "/" + taskId + "_cleaned.json";
            File cleanedFile = new File(cleanedPath);

            if (!cleanedFile.exists()) {
                return Mono.error(new RuntimeException("Cleaned file not found: " + cleanedPath));
            }

            try {
                String documentId = difyService.uploadDocument(
                        cleanedFile,
                        task.getFileName() + "_cleaned.json",
                        uploadToPublicKnowledge).block();

                Map<String, Object> resultData = new HashMap<>();
                resultData.put("difyDocumentId", documentId);
                resultData.put("difyUploadStatus", "success");
                resultData.put("knowledgeBase", uploadToPublicKnowledge ? "public" : "private");

                task.setResultData(objectMapper.writeValueAsString(resultData));
                taskRepository.save(task);

                log.info("文档已上传到 Dify，文档ID: {}, 任务ID: {}", documentId, taskId);
                return Mono.just(documentId);
            } catch (Exception e) {
                log.error("上传到 Dify 失败，任务ID: {}", taskId, e);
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

    private Mono<String> saveTaskResult(String taskId, String rawMarkdownPath, String outlinePath, String cleanedPath,
            String originalFileName) {
        return Mono.fromCallable(() -> {
            Map<String, Object> resultData = new HashMap<>();
            resultData.put("rawMarkdownPath", rawMarkdownPath);
            resultData.put("outlinePath", outlinePath);
            resultData.put("cleanedContentPath", cleanedPath);

            DocumentProcessTask task = taskRepository.findByTaskId(taskId)
                    .orElseThrow(() -> new RuntimeException("Task not found: " + taskId));

            task.setResultData(objectMapper.writeValueAsString(resultData));
            taskRepository.save(task);
            log.info("任务结果已保存，任务ID: {}", taskId);
            return taskId;
        }).subscribeOn(Schedulers.boundedElastic());
    }

    private void updateTaskStatus(String taskId, String status, int progress, String message) {
        taskRepository.findByTaskId(taskId).ifPresent(task -> {
            task.setStatus(status);
            task.setProgress(progress);
            task.setProgressMessage(message);
            task.setUpdatedAt(LocalDateTime.now());
            taskRepository.save(task);
            if (message != null) {
                log.info("任务状态更新: 任务ID={}, 状态={}, 进度={}%, {}", taskId, status, progress, message);
            } else {
                log.info("任务状态更新: 任务ID={}, 状态={}, 进度={}%", taskId, status, progress);
            }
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