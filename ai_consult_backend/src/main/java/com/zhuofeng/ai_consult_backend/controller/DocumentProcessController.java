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

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

            String savedFileName = System.currentTimeMillis() + "_" + fileName;
            Path filePath = Paths.get(UPLOAD_DIR, savedFileName);
            file.transferTo(filePath.toFile());

            Long createdBy = null;
            if (authentication != null && authentication.getPrincipal() instanceof User) {
                createdBy = ((User) authentication.getPrincipal()).getId();
            }

            asyncTaskManagerService.submitTaskAsync(filePath.toString(), createdBy);

            response.put("fileName", fileName);
            response.put("fileSize", file.getSize());
            response.put("filePath", filePath.toString());
            response.put("autoUploadToDify", autoUploadToDify);

            return ResponseEntity.ok(ApiResponse.success("Document uploaded and processing started", response));

        } catch (IOException e) {
            log.error("Failed to upload file", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to upload file: " + e.getMessage()));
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
            @RequestParam(required = false) String status,
            Authentication authentication) {

        List<DocumentProcessTask> tasks;

        if (status != null && !status.isEmpty()) {
            tasks = asyncTaskManagerService.getTasksByStatus(status);
        } else if (authentication != null && authentication.getPrincipal() instanceof User) {
            Long createdBy = ((User) authentication.getPrincipal()).getId();
            tasks = asyncTaskManagerService.getTasksByCreatedBy(createdBy);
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
        llmConfigService.updateLLMConfig(configDTO);
        return ResponseEntity.ok(ApiResponse.success("LLM config updated successfully", null));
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
