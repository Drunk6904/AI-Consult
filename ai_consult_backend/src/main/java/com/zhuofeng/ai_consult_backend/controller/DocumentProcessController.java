package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.dto.LLMConfigDTO;
import com.zhuofeng.ai_consult_backend.model.DocumentProcessTask;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.service.AsyncTaskManagerService;
import com.zhuofeng.ai_consult_backend.service.LLMConfigService;
import com.zhuofeng.ai_consult_backend.vo.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/document-process")
public class DocumentProcessController {

    private static final String UPLOAD_DIR = "document_uploads";

    private final AsyncTaskManagerService asyncTaskManagerService;
    private final LLMConfigService llmConfigService;

    @Value("${document.cleanup.auto-upload-to-dify:false}")
    private boolean autoUploadToDify;

    @Autowired
    public DocumentProcessController(
            AsyncTaskManagerService asyncTaskManagerService,
            LLMConfigService llmConfigService) {
        this.asyncTaskManagerService = asyncTaskManagerService;
        this.llmConfigService = llmConfigService;
        ensureUploadDirectoryExists();
    }

    private void ensureUploadDirectoryExists() {
        Path uploadPath = Paths.get(UPLOAD_DIR);
        if (!Files.exists(uploadPath)) {
            try {
                Files.createDirectories(uploadPath);
            } catch (IOException e) {
                log.error("Failed to create upload directory", e);
            }
        }
    }

    @PostMapping("/upload")
    public ResponseEntity<ApiResponse<Map<String, Object>>> uploadAndProcessDocument(
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {

        Map<String, Object> response = new HashMap<>();

        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.badRequest("File is empty"));
            }

            String fileName = file.getOriginalFilename();
            String fileExtension = getFileExtension(fileName);

            if (!isAllowedFileType(fileExtension)) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.badRequest("File type not allowed"));
            }

            String savedFileName = UUID.randomUUID().toString() + "." + fileExtension;
            Path filePath = Paths.get(UPLOAD_DIR, savedFileName);

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
            }

            Long createdBy = null;
            if (authentication != null && authentication.getPrincipal() instanceof User) {
                createdBy = ((User) authentication.getPrincipal()).getId();
            }

            asyncTaskManagerService.createPendingTask(filePath.toString(), fileName, createdBy);

            response.put("fileName", fileName);
            response.put("savedFileName", savedFileName);
            response.put("fileSize", file.getSize());
            response.put("filePath", filePath.toString());

            return ResponseEntity.ok(ApiResponse.success("Document uploaded successfully", response));

        } catch (IOException e) {
            log.error("Failed to upload file", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to upload file: " + e.getMessage()));
        }
    }

    @PostMapping("/tasks/{taskId}/process")
    public ResponseEntity<ApiResponse<Map<String, Object>>> startProcessing(@PathVariable String taskId) {
        try {
            DocumentProcessTask task = asyncTaskManagerService.getTaskStatus(taskId);
            if (task == null) {
                return ResponseEntity.ok(ApiResponse.notFound("Task not found"));
            }

            if (!"pending".equals(task.getStatus()) && !"failed".equals(task.getStatus())) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.badRequest("Task cannot be processed in current status: " + task.getStatus()));
            }

            asyncTaskManagerService.startProcessing(taskId);

            Map<String, Object> response = new HashMap<>();
            response.put("taskId", taskId);
            response.put("message", "Processing started");

            return ResponseEntity.ok(ApiResponse.success("Processing started", response));

        } catch (Exception e) {
            log.error("Failed to start processing", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to start processing: " + e.getMessage()));
        }
    }

    @PostMapping("/tasks/{taskId}/upload-to-dify")
    public ResponseEntity<ApiResponse<Map<String, Object>>> uploadToDify(@PathVariable String taskId) {
        try {
            DocumentProcessTask task = asyncTaskManagerService.getTaskStatus(taskId);
            if (task == null) {
                return ResponseEntity.ok(ApiResponse.notFound("Task not found"));
            }

            if (!"completed".equals(task.getStatus())) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.badRequest("Task must be completed before uploading to Dify"));
            }

            asyncTaskManagerService.uploadToDify(taskId);

            Map<String, Object> response = new HashMap<>();
            response.put("taskId", taskId);
            response.put("message", "Upload to Dify started");

            return ResponseEntity.ok(ApiResponse.success("Upload to Dify started", response));

        } catch (Exception e) {
            log.error("Failed to upload to Dify", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to upload to Dify: " + e.getMessage()));
        }
    }

    @GetMapping("/tasks/{taskId}/content")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getTaskContent(@PathVariable String taskId) {
        try {
            Map<String, Object> content = asyncTaskManagerService.getTaskContent(taskId);
            if (content == null) {
                return ResponseEntity.ok(ApiResponse.notFound("Task not found"));
            }
            return ResponseEntity.ok(ApiResponse.success(content));
        } catch (Exception e) {
            log.error("Failed to get task content", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to get task content: " + e.getMessage()));
        }
    }

    @GetMapping("/tasks/{taskId}/download")
    public ResponseEntity<org.springframework.core.io.Resource> downloadOriginalFile(@PathVariable String taskId) {
        try {
            DocumentProcessTask task = asyncTaskManagerService.getTaskStatus(taskId);
            if (task == null) {
                return ResponseEntity.notFound().build();
            }

            java.io.File file = new java.io.File(task.getFilePath());
            if (!file.exists()) {
                return ResponseEntity.notFound().build();
            }

            org.springframework.core.io.UrlResource resource = new org.springframework.core.io.UrlResource(file.toURI());

            String contentType = "application/octet-stream";
            if (task.getFileType() != null) {
                switch (task.getFileType().toLowerCase()) {
                    case "pdf":
                        contentType = "application/pdf";
                        break;
                    case "doc":
                        contentType = "application/msword";
                        break;
                    case "docx":
                        contentType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
                        break;
                    case "xls":
                        contentType = "application/vnd.ms-excel";
                        break;
                    case "xlsx":
                        contentType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                        break;
                    case "txt":
                        contentType = "text/plain";
                        break;
                    case "md":
                        contentType = "text/markdown";
                        break;
                }
            }

            return ResponseEntity.ok()
                    .contentType(org.springframework.http.MediaType.parseMediaType(contentType))
                    .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + java.net.URLEncoder.encode(task.getFileName(), "UTF-8") + "\"")
                    .body(resource);

        } catch (Exception e) {
            log.error("Failed to download file", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/tasks/{taskId}")
    public ResponseEntity<ApiResponse<DocumentProcessTask>> getTaskStatus(@PathVariable String taskId) {
        DocumentProcessTask task = asyncTaskManagerService.getTaskStatus(taskId);
        if (task == null) {
            return ResponseEntity.ok(ApiResponse.notFound("Task not found"));
        }
        return ResponseEntity.ok(ApiResponse.success(task));
    }

    @GetMapping("/tasks")
    public ResponseEntity<ApiResponse<List<DocumentProcessTask>>> getTasks(
            @RequestParam(required = false) String status) {

        List<DocumentProcessTask> tasks;

        if (status != null && !status.isEmpty()) {
            tasks = asyncTaskManagerService.getTasksByStatus(status);
        } else {
            tasks = asyncTaskManagerService.getAllTasks();
        }

        return ResponseEntity.ok(ApiResponse.success(tasks));
    }

    @GetMapping("/llm-config")
    public ResponseEntity<ApiResponse<LLMConfigDTO>> getLLMConfig() {
        LLMConfigDTO config = llmConfigService.getLLMConfig();
        return ResponseEntity.ok(ApiResponse.success(config));
    }

    @PutMapping("/llm-config")
    public ResponseEntity<ApiResponse<Void>> updateLLMConfig(@RequestBody LLMConfigDTO configDTO) {
        try {
            llmConfigService.updateLLMConfig(configDTO);
            return ResponseEntity.ok(ApiResponse.success("LLM config updated successfully", null));
        } catch (Exception e) {
            System.err.println("Error updating LLM config: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/llm-config/defaults")
    public ResponseEntity<ApiResponse<LLMConfigDTO>> getDefaultLLMConfig() {
        LLMConfigDTO defaults = llmConfigService.getDefaultLLMConfig();
        return ResponseEntity.ok(ApiResponse.success(defaults));
    }

    @PostMapping("/llm-config/reset")
    public ResponseEntity<ApiResponse<Void>> resetLLMConfigToDefaults() {
        llmConfigService.resetToDefaults();
        return ResponseEntity.ok(ApiResponse.success("LLM config reset to defaults successfully", null));
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
    }

    private boolean isAllowedFileType(String extension) {
        String[] allowedExtensions = { "pdf", "doc", "docx", "xls", "xlsx", "txt", "md" };
        for (String allowed : allowedExtensions) {
            if (allowed.equals(extension)) {
                return true;
            }
        }
        return false;
    }
}
