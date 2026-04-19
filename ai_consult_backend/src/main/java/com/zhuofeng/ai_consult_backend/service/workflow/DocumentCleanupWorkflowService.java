package com.zhuofeng.ai_consult_backend.service.workflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.model.DocumentProcessTask;
import com.zhuofeng.ai_consult_backend.repository.DocumentProcessTaskRepository;
import com.zhuofeng.ai_consult_backend.service.DifyService;
import com.zhuofeng.ai_consult_backend.service.chunker.JsonToTextChunkerService;
import com.zhuofeng.ai_consult_backend.service.converter.DocumentConverterService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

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
public class DocumentCleanupWorkflowService {

    private final DocumentConverterService documentConverterService;
    private final OutlineGeneratorService outlineGeneratorService;
    private final ContentCleanerService contentCleanerService;
    private final TableDataCleanerService tableDataCleanerService;
    private final DocumentProcessTaskRepository taskRepository;
    private final ObjectMapper objectMapper;
    private final DifyService difyService;
    private final JsonToTextChunkerService jsonToTextChunkerService;

    @Value("${document.cleanup.output.dir:./cleaned_documents}")
    private String outputDirectory;

    @Value("${document.cleanup.auto-upload-to-dify:false}")
    private boolean autoUploadToDify;

    @Value("${document.cleanup.upload-to-public-knowledge:true}")
    private boolean uploadToPublicKnowledge;

    @Value("${dify.public-knowledge-base-id:9dea1ed9-6878-4c41-8d19-e8c323267dff}")
    private String publicKnowledgeBaseId;

    @Value("${dify.chunking.max_tokens:1024}")
    private int maxTokens;

    @Value("${dify.chunking.overlap:50}")
    private int overlap;

    @Autowired
    public DocumentCleanupWorkflowService(
            DocumentConverterService documentConverterService,
            OutlineGeneratorService outlineGeneratorService,
            ContentCleanerService contentCleanerService,
            TableDataCleanerService tableDataCleanerService,
            DocumentProcessTaskRepository taskRepository,
            ObjectMapper objectMapper,
            DifyService difyService,
            JsonToTextChunkerService jsonToTextChunkerService) {
        this.documentConverterService = documentConverterService;
        this.outlineGeneratorService = outlineGeneratorService;
        this.contentCleanerService = contentCleanerService;
        this.tableDataCleanerService = tableDataCleanerService;
        this.taskRepository = taskRepository;
        this.objectMapper = objectMapper;
        this.difyService = difyService;
        this.jsonToTextChunkerService = jsonToTextChunkerService;
    }

    public Mono<String> startCleanupWorkflow(String taskId, String filePath, String originalFileName) {
        log.info("启动文档清洗工作流，任务ID: {}, 文件路径: {}", taskId, filePath);

        String extension = getFileExtension(originalFileName);
        if ("xls".equals(extension) || "xlsx".equals(extension)) {
            return cleanExcelWorkflow(taskId, filePath, originalFileName);
        }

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
                                        String message = String.format("正在清洗内容 (%d/%d)", progress.getCurrent(),
                                                progress.getTotal());
                                        updateTaskStatus(taskId, "cleaning_content", overallProgress, message);
                                    })
                                            .flatMap(cleanedContent -> Mono.fromCallable(() -> {
                                                updateTaskStatus(taskId, "saving_cleaned", 80, "内容已清洗");
                                                return saveCleanedContent(taskId, cleanedContent);
                                            }).subscribeOn(Schedulers.boundedElastic())
                                                    .flatMap(cleanedPath -> {
                                                        // 将 JSON 转换为 TXT 格式（带分隔符）
                                                        updateTaskStatus(taskId, "converting_txt", 85, "正在转换为 TXT 格式");
                                                        return Mono.fromCallable(() -> {
                                                            try {
                                                                File cleanedFile = new File(cleanedPath);
                                                                String txtFilePath = jsonToTextChunkerService
                                                                        .convertJsonToTxt(cleanedFile);
                                                                log.info("JSON 已转换为 TXT: {}", txtFilePath);
                                                                // 返回包含 cleanedPath 和 txtPath 的数组
                                                                return new String[] { cleanedPath, txtFilePath };
                                                            } catch (Exception e) {
                                                                log.error("转换 TXT 失败", e);
                                                                throw new RuntimeException("转换 TXT 失败", e);
                                                            }
                                                        }).subscribeOn(Schedulers.boundedElastic());
                                                    })
                                                    .flatMap(paths -> {
                                                        String cleanedPath = paths[0];
                                                        String txtPath = paths[1];
                                                        updateTaskStatus(taskId, "processed", 100, "处理完成");
                                                        return saveTaskResult(taskId, rawMarkdownPath, outlinePath,
                                                                cleanedPath, txtPath, originalFileName);
                                                    }));
                                }));
            } catch (Exception e) {
                return Mono.error(e);
            }
        });
    }

    private Mono<String> cleanExcelWorkflow(String taskId, String filePath, String originalFileName) {
        log.info("Excel 文件走专用清洗流程，任务ID: {}", taskId);

        return Mono.defer(() -> {
            try {
                updateTaskStatus(taskId, "processing_table", 10, "正在处理表格数据");

                DocumentProcessTask task = taskRepository.findByTaskId(taskId)
                        .orElseThrow(() -> new RuntimeException("Task not found: " + taskId));
                String tableConfig = task.getTableConfig();
                Map<String, Object> cleanedContent = tableDataCleanerService.cleanExcelData(filePath, tableConfig);
                log.info("Excel 表格数据清洗完成，共 {} 个分段", cleanedContent.size());

                updateTaskStatus(taskId, "saving_cleaned", 50, "表格数据已处理");

                String cleanedPath = saveCleanedContent(taskId, cleanedContent);

                updateTaskStatus(taskId, "converting_txt", 70, "正在转换为 TXT 格式");

                File cleanedFile = new File(cleanedPath);
                String txtFilePath = jsonToTextChunkerService.convertJsonToTxt(cleanedFile);
                log.info("JSON 已转换为 TXT: {}", txtFilePath);

                updateTaskStatus(taskId, "processed", 100, "处理完成");

                Map<String, Object> resultData = new HashMap<>();
                resultData.put("cleanedContentPath", cleanedPath);
                resultData.put("txtFilePath", txtFilePath);
                resultData.put("segmentCount", cleanedContent.size());

                task.setResultData(objectMapper.writeValueAsString(resultData));
                taskRepository.save(task);

                log.info("Excel 清洗任务完成，任务 ID: {}, TXT 文件路径：{}", taskId, txtFilePath);
                return Mono.just(taskId);

            } catch (Exception e) {
                log.error("Excel 清洗工作流执行失败，任务ID: {}", taskId, e);
                return Mono.error(e);
            }
        });
    }

    public Mono<String> uploadToDify(String taskId, String knowledgeBaseId) {
        log.info("上传文档到 Dify，任务 ID: {}, 知识库 ID: {}", taskId, knowledgeBaseId);

        return Mono.defer(() -> {
            DocumentProcessTask task = taskRepository.findByTaskId(taskId)
                    .orElseThrow(() -> new RuntimeException("Task not found: " + taskId));

            String cleanedPath = outputDirectory + "/" + taskId + "_cleaned.json";
            File cleanedFile = new File(cleanedPath);

            if (!cleanedFile.exists()) {
                return Mono.error(new RuntimeException("Cleaned file not found: " + cleanedPath));
            }

            try {
                log.info("将 JSON 转换为 TXT 格式，使用分隔符区分段落");
                String txtFilePath = jsonToTextChunkerService.convertJsonToTxt(cleanedFile);
                File txtFile = new File(txtFilePath);

                log.info("按分隔符分块，maxTokens={}, overlap={}", maxTokens, overlap);
                List<String> chunks = jsonToTextChunkerService.chunkTxtFile(txtFilePath, maxTokens, overlap);
                log.info("文本被分为 {} 个块", chunks.size());

                String chunkedFilePath = jsonToTextChunkerService.saveChunksToTempFile(chunks);
                File chunkedFile = new File(chunkedFilePath);

                log.info("上传 TXT 文件到 Dify 知识库: {}", knowledgeBaseId);
                String documentId = difyService.uploadDocumentToKnowledgeBase(
                        chunkedFile,
                        task.getFileName() + "_chunked.txt",
                        knowledgeBaseId).block();

                task.setDifyDocumentId(documentId);

                Map<String, Object> resultData = new HashMap<>();
                resultData.put("difyDocumentId", documentId);
                resultData.put("difyUploadStatus", "success");
                resultData.put("knowledgeBaseId", knowledgeBaseId);
                resultData.put("chunkCount", chunks.size());
                resultData.put("txtFilePath", txtFilePath);
                resultData.put("chunkedFilePath", chunkedFilePath);

                task.setResultData(objectMapper.writeValueAsString(resultData));
                taskRepository.save(task);

                log.info("文档已上传到 Dify，文档 ID: {}, 任务 ID: {}, 分块数：{}", documentId, taskId, chunks.size());
                return Mono.just(documentId);
            } catch (Exception e) {
                log.error("上传到 Dify 失败，任务 ID: {}", taskId, e);
                return Mono.error(e);
            }
        });
    }

    public Mono<String> uploadToDify(String taskId) {
        return uploadToDify(taskId, publicKnowledgeBaseId);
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
            String txtPath, String originalFileName) {
        return Mono.fromCallable(() -> {
            Map<String, Object> resultData = new HashMap<>();
            resultData.put("rawMarkdownPath", rawMarkdownPath);
            resultData.put("outlinePath", outlinePath);
            resultData.put("cleanedContentPath", cleanedPath);
            resultData.put("txtFilePath", txtPath);

            DocumentProcessTask task = taskRepository.findByTaskId(taskId)
                    .orElseThrow(() -> new RuntimeException("Task not found: " + taskId));

            task.setResultData(objectMapper.writeValueAsString(resultData));
            taskRepository.save(task);
            log.info("任务结果已保存，任务 ID: {}, TXT 文件路径：{}", taskId, txtPath);
            return taskId;
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Transactional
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