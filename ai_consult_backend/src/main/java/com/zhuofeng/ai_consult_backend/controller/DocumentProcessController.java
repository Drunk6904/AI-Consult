package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.dto.LLMConfigDTO;
import com.zhuofeng.ai_consult_backend.model.DocumentProcessTask;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.service.AsyncTaskManagerService;
import com.zhuofeng.ai_consult_backend.service.LLMConfigService;
import com.zhuofeng.ai_consult_backend.service.converter.DocumentConverterService;
import com.zhuofeng.ai_consult_backend.service.workflow.ExcelPreviewService;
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
    private final DocumentConverterService documentConverterService;
    private final ExcelPreviewService excelPreviewService;

    @Value("${document.cleanup.auto-upload-to-dify:false}")
    private boolean autoUploadToDify;

    @Autowired
    public DocumentProcessController(
            AsyncTaskManagerService asyncTaskManagerService,
            LLMConfigService llmConfigService,
            DocumentConverterService documentConverterService,
            ExcelPreviewService excelPreviewService) {
        this.asyncTaskManagerService = asyncTaskManagerService;
        this.llmConfigService = llmConfigService;
        this.documentConverterService = documentConverterService;
        this.excelPreviewService = excelPreviewService;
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
            @RequestParam(value = "autoProcess", required = false, defaultValue = "false") boolean autoProcess,
            @RequestParam(value = "knowledgeBaseId", required = false) String knowledgeBaseId,
            @RequestParam(value = "knowledgeBaseName", required = false) String knowledgeBaseName,
            Authentication authentication) {

        Map<String, Object> response = new HashMap<>();

        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.badRequest("File is empty"));
            }

            String fileName = file.getOriginalFilename();
            String fileExtension = getFileExtension(fileName);

            if (!documentConverterService.isSupportedFile(fileName)) {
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

            DocumentProcessTask task = asyncTaskManagerService.createPendingTask(
                    filePath.toString(), fileName, createdBy, knowledgeBaseId, knowledgeBaseName);

            if (autoProcess) {
                asyncTaskManagerService.startProcessing(task.getTaskId());
            }

            response.put("taskId", task.getTaskId());
            response.put("fileName", fileName);
            response.put("savedFileName", savedFileName);
            response.put("fileSize", file.getSize());
            response.put("filePath", filePath.toString());
            response.put("autoProcess", autoProcess);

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
    public ResponseEntity<ApiResponse<Map<String, Object>>> uploadToDify(
            @PathVariable String taskId,
            @RequestParam(value = "knowledgeBaseId", required = false) String knowledgeBaseId,
            @RequestParam(value = "knowledgeBaseName", required = false) String knowledgeBaseName) {
        try {
            DocumentProcessTask task = asyncTaskManagerService.getTaskStatus(taskId);
            if (task == null) {
                return ResponseEntity.ok(ApiResponse.notFound("Task not found"));
            }

            if (!"processed".equals(task.getStatus()) && !"completed".equals(task.getStatus()) && !"dify_uploaded".equals(task.getStatus()) && !"uploaded".equals(task.getStatus())) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.badRequest("Task must be processed before uploading to Dify. Current status: " + task.getStatus()));
            }

            asyncTaskManagerService.uploadToDify(taskId, knowledgeBaseId, knowledgeBaseName);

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

    @DeleteMapping("/tasks/{taskId}")
    public ResponseEntity<ApiResponse<Void>> deleteTask(@PathVariable String taskId) {
        boolean deleted = asyncTaskManagerService.deleteTask(taskId);
        if (deleted) {
            return ResponseEntity.ok(ApiResponse.success("Task deleted successfully", null));
        } else {
            return ResponseEntity.ok(ApiResponse.notFound("Task not found"));
        }
    }

    @PutMapping("/tasks/{taskId}")
    public ResponseEntity<ApiResponse<DocumentProcessTask>> updateTask(
            @PathVariable String taskId,
            @RequestBody Map<String, Object> request) {
        try {
            String fileName = (String) request.get("fileName");
            String knowledgeBaseId = (String) request.get("targetKnowledgeBaseId");
            String knowledgeBaseName = (String) request.get("targetKnowledgeBaseName");
            
            DocumentProcessTask updatedTask = asyncTaskManagerService.updateTask(
                    taskId, fileName, knowledgeBaseId, knowledgeBaseName);
            
            if (updatedTask == null) {
                return ResponseEntity.ok(ApiResponse.notFound("Task not found"));
            }
            return ResponseEntity.ok(ApiResponse.success("Task updated successfully", updatedTask));
        } catch (RuntimeException e) {
            log.error("Failed to update task", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.badRequest(e.getMessage()));
        }
    }

    @GetMapping("/tasks/stats")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getTaskStats() {
        Map<String, Long> stats = asyncTaskManagerService.getTaskStats();
        return ResponseEntity.ok(ApiResponse.success(stats));
    }

    @DeleteMapping("/tasks/batch")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteTasks(@RequestBody Map<String, Object> request) {
        @SuppressWarnings("unchecked")
        List<String> taskIds = (List<String>) request.get("taskIds");
        if (taskIds == null || taskIds.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.badRequest("taskIds is required"));
        }
        Map<String, Object> result = asyncTaskManagerService.deleteTasks(taskIds);
        return ResponseEntity.ok(ApiResponse.success("Batch delete completed", result));
    }

    @PostMapping("/tasks/batch-process")
    public ResponseEntity<ApiResponse<Map<String, Object>>> startBatchProcessing(@RequestBody Map<String, Object> request) {
        @SuppressWarnings("unchecked")
        List<String> taskIds = (List<String>) request.get("taskIds");
        if (taskIds == null || taskIds.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.badRequest("taskIds is required"));
        }
        
        asyncTaskManagerService.startBatchProcessing(taskIds);
        
        Map<String, Object> result = new HashMap<>();
        result.put("total", taskIds.size());
        result.put("message", "Batch processing started");
        
        return ResponseEntity.ok(ApiResponse.success("Batch processing started", result));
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

    @GetMapping("/tasks/{taskId}/excel-preview")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getExcelPreview(@PathVariable String taskId) {
        try {
            Map<String, Object> preview = excelPreviewService.getExcelPreview(taskId);
            return ResponseEntity.ok(ApiResponse.success(preview));
        } catch (IOException e) {
            log.error("Failed to get Excel preview", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to get Excel preview: " + e.getMessage()));
        }
    }

    @PostMapping("/tasks/{taskId}/table-config")
    public ResponseEntity<ApiResponse<Void>> saveTableConfig(
            @PathVariable String taskId,
            @RequestBody Map<String, Object> config) {
        try {
            excelPreviewService.saveTableConfig(taskId, config);
            return ResponseEntity.ok(ApiResponse.success("Table config saved successfully", null));
        } catch (IOException e) {
            log.error("Failed to save table config", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to save table config: " + e.getMessage()));
        }
    }

    @GetMapping("/tasks/{taskId}/table-config")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getTableConfig(@PathVariable String taskId) {
        try {
            Map<String, Object> config = excelPreviewService.getTableConfig(taskId);
            if (config == null) {
                return ResponseEntity.ok(ApiResponse.success(null));
            }
            return ResponseEntity.ok(ApiResponse.success(config));
        } catch (IOException e) {
            log.error("Failed to get table config", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to get table config: " + e.getMessage()));
        }
    }

    @PostMapping("/tasks/{taskId}/reupload")
    public ResponseEntity<ApiResponse<Map<String, Object>>> reuploadDocument(
            @PathVariable String taskId,
            @RequestParam("file") MultipartFile file) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.badRequest("File is empty"));
            }
            
            DocumentProcessTask existingTask = asyncTaskManagerService.getTaskStatus(taskId);
            if (existingTask == null) {
                return ResponseEntity.ok(ApiResponse.notFound("Task not found"));
            }
            
            String fileName = file.getOriginalFilename();
            String fileExtension = getFileExtension(fileName);
            
            if (!documentConverterService.isSupportedFile(fileName)) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.badRequest("File type not allowed"));
            }
            
            String savedFileName = UUID.randomUUID().toString() + "." + fileExtension;
            Path filePath = Paths.get(UPLOAD_DIR, savedFileName);
            
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
            }
            
            DocumentProcessTask updatedTask = asyncTaskManagerService.reuploadDocument(
                    taskId, filePath.toString(), fileName);
            
            if (updatedTask == null) {
                return ResponseEntity.ok(ApiResponse.notFound("Task not found"));
            }
            
            response.put("taskId", updatedTask.getTaskId());
            response.put("fileName", updatedTask.getFileName());
            response.put("fileSize", updatedTask.getFileSize());
            response.put("message", "Document re-uploaded successfully");
            
            return ResponseEntity.ok(ApiResponse.success("Document re-uploaded successfully", response));
            
        } catch (IOException e) {
            log.error("Failed to re-upload file", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to re-upload file: " + e.getMessage()));
        } catch (RuntimeException e) {
            log.error("Failed to re-upload document", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to re-upload document: " + e.getMessage()));
        }
    }

    @GetMapping("/tasks/{taskId}/dify-status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> checkDifyDocumentStatus(@PathVariable String taskId) {
        try {
            DocumentProcessTask task = asyncTaskManagerService.getTaskStatus(taskId);
            if (task == null) {
                return ResponseEntity.ok(ApiResponse.notFound("Task not found"));
            }
            
            if (task.getDifyDocumentId() == null || task.getDifyDocumentId().isEmpty()) {
                Map<String, Object> response = new HashMap<>();
                response.put("exists", false);
                response.put("message", "Document not uploaded to Dify");
                return ResponseEntity.ok(ApiResponse.success(response));
            }
            
            String knowledgeBaseId = task.getTargetKnowledgeBaseId();
            if (knowledgeBaseId == null || knowledgeBaseId.isEmpty()) {
                Map<String, Object> response = new HashMap<>();
                response.put("exists", false);
                response.put("message", "Knowledge base not specified");
                return ResponseEntity.ok(ApiResponse.success(response));
            }
            
            Map<String, Object> response = asyncTaskManagerService.checkDifyDocumentStatus(
                    task.getDifyDocumentId(), knowledgeBaseId);
            
            return ResponseEntity.ok(ApiResponse.success(response));
            
        } catch (Exception e) {
            log.error("Failed to check Dify document status", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to check Dify document status: " + e.getMessage()));
        }
    }

    @PostMapping("/tasks/{taskId}/reprocess-dify")
    public ResponseEntity<ApiResponse<Map<String, Object>>> reprocessDifyDocument(@PathVariable String taskId) {
        try {
            DocumentProcessTask task = asyncTaskManagerService.getTaskStatus(taskId);
            if (task == null) {
                return ResponseEntity.ok(ApiResponse.notFound("Task not found"));
            }
            
            if (task.getDifyDocumentId() == null || task.getDifyDocumentId().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.badRequest("Document not uploaded to Dify"));
            }
            
            String knowledgeBaseId = task.getTargetKnowledgeBaseId();
            if (knowledgeBaseId == null || knowledgeBaseId.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.badRequest("Knowledge base not specified"));
            }
            
            boolean success = asyncTaskManagerService.reprocessDifyDocument(
                    task.getDifyDocumentId(), knowledgeBaseId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("taskId", taskId);
            response.put("documentId", task.getDifyDocumentId());
            response.put("success", success);
            response.put("message", success ? "Document reprocessing started" : "Failed to reprocess document");
            
            return ResponseEntity.ok(ApiResponse.success(response));
            
        } catch (Exception e) {
            log.error("Failed to reprocess Dify document", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to reprocess Dify document: " + e.getMessage()));
        }
    }

    @PostMapping("/tasks/{taskId}/reprocess-json-to-txt")
    public ResponseEntity<ApiResponse<Map<String, Object>>> reprocessJsonToTxt(@PathVariable String taskId) {
        try {
            DocumentProcessTask task = asyncTaskManagerService.getTaskStatus(taskId);
            if (task == null) {
                return ResponseEntity.ok(ApiResponse.notFound("Task not found"));
            }
            
            String txtFilePath = asyncTaskManagerService.reprocessJsonToTxt(taskId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("taskId", taskId);
            response.put("txtFilePath", txtFilePath);
            response.put("message", "JSON reprocessed to TXT successfully");
            
            return ResponseEntity.ok(ApiResponse.success(response));
            
        } catch (Exception e) {
            log.error("Failed to reprocess JSON to TXT", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to reprocess JSON to TXT: " + e.getMessage()));
        }
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
    }
}
