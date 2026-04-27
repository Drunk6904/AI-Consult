package com.zhuofeng.ai_consult_backend.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.zhuofeng.ai_consult_backend.service.converter.DocumentConverterService;
import com.zhuofeng.ai_consult_backend.service.DifyService;
import com.zhuofeng.ai_consult_backend.service.DocumentParserService;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/knowledge")
public class KnowledgeController {
    private static final Logger log = LoggerFactory.getLogger(KnowledgeController.class);

    private static final String UPLOAD_DIR = "uploads";
    private final DocumentConverterService documentConverterService;
    private final DocumentParserService documentParserService;
    private final DifyService difyService;

    public KnowledgeController(DocumentConverterService documentConverterService, DocumentParserService documentParserService, DifyService difyService) {
        this.documentConverterService = documentConverterService;
        this.documentParserService = documentParserService;
        this.difyService = difyService;
        // 创建上传目录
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
    public ResponseEntity<Map<String, Object>> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "isPublic", defaultValue = "true") boolean isPublic) {

        Map<String, Object> response = new HashMap<>();

        try {
            if (file.isEmpty()) {
                response.put("success", false);
                response.put("message", "File is empty");
                return ResponseEntity.badRequest().body(response);
            }

            // 获取文件名和扩展名
            String fileName = file.getOriginalFilename();

            // 验证文件类型
            if (!documentConverterService.isSupportedFile(fileName)) {
                response.put("success", false);
                response.put("message", "File type not allowed");
                return ResponseEntity.badRequest().body(response);
            }

            // 保存文件
            Path filePath = Paths.get(UPLOAD_DIR, fileName);
            file.transferTo(filePath);

            // 解析文件
            try {
                String content = documentParserService.parseDocument(filePath.toString());
                log.info("Document parsed successfully, content length: {}", content.length());

                // 分块处理
                List<String> chunks = documentParserService.chunkText(content, 1000);
                log.info("Text chunked successfully, chunk count: {}", chunks.size());

                response.put("contentLength", content.length());
                response.put("chunkCount", chunks.size());
            } catch (Exception e) {
                log.error("Failed to parse document", e);
                response.put("parseError", e.getMessage());
            }

            // 上传到Dify知识库
            try {
                log.info("Attempting to upload file to Dify: {}", fileName);
                log.info("Target knowledge base: {}", isPublic ? "Public" : "Private");
                String documentId = difyService.uploadDocument(filePath.toFile(), fileName, isPublic).block();
                log.info("File uploaded to Dify successfully, document ID: {}", documentId);
                response.put("difyDocumentId", documentId);
                response.put("difyStatus", "success");
                response.put("knowledgeBase", isPublic ? "public" : "private");
            } catch (Exception e) {
                log.error("Failed to upload to Dify", e);
                response.put("difyError", e.getMessage());
                response.put("difyStatus", "failed");
                // 即使Dify上传失败，也继续返回成功，因为文件已经成功保存到本地
                log.info("File saved locally even though Dify upload failed");
            }

            // 构建响应
            response.put("success", true);
            response.put("message", "File uploaded successfully");
            response.put("fileName", fileName);
            response.put("fileSize", file.getSize());
            response.put("fileType", file.getContentType());

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            log.error("Failed to upload file", e);
            response.put("success", false);
            response.put("message", "Failed to upload file: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
    }

    /**
     * 获取知识库文档列表
     * 
     * @param knowledgeBaseId 知识库 ID
     * @return 文档列表
     */
    @GetMapping("/documents")
    public ResponseEntity<Map<String, Object>> listDocuments(
            @RequestParam(value = "knowledgeBaseId") String knowledgeBaseId) {
        Map<String, Object> response = new HashMap<>();

        try {
            log.info("Attempting to get document list from Dify");
            log.info("Target knowledge base ID: {}", knowledgeBaseId);
            Map<String, Object> documents = difyService.listDocumentsByKnowledgeBaseId(knowledgeBaseId).block();
            log.info("Retrieved document list from Dify successfully");
            log.info("Dify response: " + documents);

            response.put("success", true);
            response.put("data", documents);
            response.put("knowledgeBaseId", knowledgeBaseId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to get document list", e);
            response.put("success", false);
            response.put("message", "Failed to get document list: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 获取知识库列表
     * 
     * @return 知识库列表
     */
    @GetMapping("/bases")
    public ResponseEntity<Map<String, Object>> listKnowledgeBases() {
        Map<String, Object> response = new HashMap<>();

        try {
            log.info("Attempting to get knowledge bases list from Dify");
            Map<String, Object> knowledgeBases = difyService.listKnowledgeBases().block();
            log.info("Retrieved knowledge bases list successfully");

            response.put("success", true);
            response.put("data", knowledgeBases);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to get knowledge bases list", e);
            response.put("success", false);
            response.put("message", "Failed to get knowledge bases list: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 删除知识库文档
     * 
     * @param documentId     文档 ID
     * @param knowledgeBaseId 知识库 ID
     * @return 删除结果
     */
    @DeleteMapping("/documents/{documentId}")
    public ResponseEntity<Map<String, Object>> deleteDocument(
            @PathVariable String documentId,
            @RequestParam(value = "knowledgeBaseId") String knowledgeBaseId) {
        Map<String, Object> response = new HashMap<>();

        try {
            log.info("Attempting to delete document from Dify: {}", documentId);
            log.info("Target knowledge base ID: {}", knowledgeBaseId);
            boolean result = difyService.deleteDocumentByKnowledgeBaseId(documentId, knowledgeBaseId).block();
            log.info("Document deleted from Dify successfully: {}", result);

            response.put("success", result);
            response.put("message", "Document deleted successfully");
            response.put("knowledgeBaseId", knowledgeBaseId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to delete document", e);
            response.put("success", false);
            response.put("message", "Failed to delete document: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 批量删除知识库文档
     * 
     * @param documentIds      文档 ID 列表
     * @param knowledgeBaseId  知识库 ID
     * @return 删除结果
     */
    @DeleteMapping("/documents/batch")
    public ResponseEntity<Map<String, Object>> batchDeleteDocuments(
            @RequestParam("documentIds") List<String> documentIds,
            @RequestParam("knowledgeBaseId") String knowledgeBaseId) {
        Map<String, Object> response = new HashMap<>();

        try {
            log.info("Attempting to batch delete documents from Dify: {}", documentIds);
            log.info("Target knowledge base ID: {}", knowledgeBaseId);

            List<String> deletedIds = new ArrayList<>();
            List<String> failedIds = new ArrayList<>();

            for (String documentId : documentIds) {
                try {
                    boolean result = difyService.deleteDocumentByKnowledgeBaseId(documentId, knowledgeBaseId).block();
                    if (result) {
                        deletedIds.add(documentId);
                    } else {
                        failedIds.add(documentId);
                    }
                } catch (Exception e) {
                    log.error("Failed to delete document: {}", documentId, e);
                    failedIds.add(documentId);
                }
            }

            log.info("Batch delete completed: {} deleted, {} failed", deletedIds.size(), failedIds.size());

            response.put("success", true);
            response.put("message", "Batch delete completed");
            response.put("deletedIds", deletedIds);
            response.put("failedIds", failedIds);
            response.put("knowledgeBaseId", knowledgeBaseId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to batch delete documents", e);
            response.put("success", false);
            response.put("message", "Failed to batch delete documents: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 检查本地文件是否存在
     * 
     * @param fileName 文件名
     * @return 文件是否存在
     */
    @GetMapping("/files/check")
    public ResponseEntity<Map<String, Object>> checkFileExists(
            @RequestParam("fileName") String fileName) {
        Map<String, Object> response = new HashMap<>();

        try {
            Path filePath = Paths.get(UPLOAD_DIR, fileName);
            boolean exists = Files.exists(filePath);

            response.put("success", true);
            response.put("exists", exists);
            response.put("fileName", fileName);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to check file existence", e);
            response.put("success", false);
            response.put("exists", false);
            response.put("message", "Failed to check file: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 获取本地文件内容
     * 
     * @param fileName 文件名
     * @return 文件内容
     */
    @GetMapping("/files/content")
    public ResponseEntity<Map<String, Object>> getFileContent(
            @RequestParam("fileName") String fileName) {
        Map<String, Object> response = new HashMap<>();

        try {
            Path filePath = Paths.get(UPLOAD_DIR, fileName);
            if (!Files.exists(filePath)) {
                response.put("success", false);
                response.put("message", "File not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            String content = Files.readString(filePath);
            response.put("success", true);
            response.put("content", content);
            response.put("fileName", fileName);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to read file content", e);
            response.put("success", false);
            response.put("message", "Failed to read file: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 获取文档详情（从 Dify）
     * 
     * @param documentId     文档 ID
     * @param knowledgeBaseId 知识库 ID
     * @return 文档详情
     */
    @GetMapping("/documents/{documentId}")
    public ResponseEntity<Map<String, Object>> getDocumentDetail(
            @PathVariable String documentId,
            @RequestParam("knowledgeBaseId") String knowledgeBaseId) {
        Map<String, Object> response = new HashMap<>();

        try {
            log.info("Attempting to get document detail from Dify: {}", documentId);
            log.info("Target knowledge base ID: {}", knowledgeBaseId);
            Map<String, Object> document = difyService.getDocumentDetailByKnowledgeBaseId(documentId, knowledgeBaseId).block();
            log.info("Retrieved document detail successfully");

            response.put("success", true);
            response.put("data", document);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to get document detail", e);
            response.put("success", false);
            response.put("message", "Failed to get document detail: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 获取文档分段列表（支持分页）
     * 
     * @param knowledgeBaseId 知识库 ID
     * @param documentId      文档 ID
     * @param page            页码（可选）
     * @param limit           每页数量（可选）
     * @return 分段列表
     */
    @GetMapping("/segments")
    public ResponseEntity<Map<String, Object>> getSegments(
            @RequestParam("knowledgeBaseId") String knowledgeBaseId,
            @RequestParam("documentId") String documentId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "limit", required = false) Integer limit) {
        Map<String, Object> response = new HashMap<>();

        try {
            Map<String, Object> segments;
            
            if (page == null && limit == null) {
                log.info("Attempting to get all segments from Dify (no pagination)");
                log.info("Knowledge base ID: {}, Document ID: {}", knowledgeBaseId, documentId);
                segments = difyService.getAllSegments(knowledgeBaseId, documentId).block();
                log.info("Retrieved all segments successfully");
            } else {
                int actualPage = (page != null && page > 0) ? page : 1;
                int actualLimit = (limit != null && limit > 0) ? limit : 100;
                log.info("Attempting to get segments from Dify with pagination");
                log.info("Knowledge base ID: {}, Document ID: {}, Page: {}, Limit: {}", 
                        knowledgeBaseId, documentId, actualPage, actualLimit);
                segments = difyService.getSegments(knowledgeBaseId, documentId, actualPage, actualLimit).block();
                log.info("Retrieved segments successfully for page {}", actualPage);
            }

            response.put("success", true);
            response.put("data", segments);
            response.put("knowledgeBaseId", knowledgeBaseId);
            response.put("documentId", documentId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to get segments", e);
            log.error("Exception type: {}", e.getClass().getName());
            log.error("Exception message: {}", e.getMessage());
            if (e.getCause() != null) {
                log.error("Caused by: {} - {}", e.getCause().getClass().getName(), e.getCause().getMessage());
            }
            response.put("success", false);
            response.put("message", "Failed to get segments: " + e.getMessage());
            response.put("errorType", e.getClass().getSimpleName());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 新增文档分段
     * 
     * @param request 请求体，包含 knowledgeBaseId, documentId, content, keywords
     * @return 新增的分段信息
     */
    @PostMapping("/segments")
    public ResponseEntity<Map<String, Object>> createSegment(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();

        try {
            String knowledgeBaseId = (String) request.get("knowledgeBaseId");
            String documentId = (String) request.get("documentId");
            String content = (String) request.get("content");
            @SuppressWarnings("unchecked")
            List<String> keywords = (List<String>) request.get("keywords");

            log.info("Attempting to create segment in Dify");
            log.info("Knowledge base ID: {}, Document ID: {}", knowledgeBaseId, documentId);

            Map<String, Object> result = difyService.createSegment(knowledgeBaseId, documentId, content, keywords)
                    .block();
            log.info("Segment created successfully");

            response.put("success", true);
            response.put("data", result);
            response.put("knowledgeBaseId", knowledgeBaseId);
            response.put("documentId", documentId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to create segment", e);
            response.put("success", false);
            response.put("message", "Failed to create segment: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 更新文档分段
     * 
     * @param segmentId 分段 ID
     * @param request   请求体，包含 knowledgeBaseId, documentId, content, keywords
     * @return 更新后的分段信息
     */
    @PostMapping("/segments/{segmentId}")
    public ResponseEntity<Map<String, Object>> updateSegment(
            @PathVariable String segmentId,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();

        try {
            String knowledgeBaseId = (String) request.get("knowledgeBaseId");
            String documentId = (String) request.get("documentId");
            String content = (String) request.get("content");
            @SuppressWarnings("unchecked")
            List<String> keywords = (List<String>) request.get("keywords");

            log.info("Attempting to update segment in Dify");
            log.info("Knowledge base ID: {}, Document ID: {}, Segment ID: {}", knowledgeBaseId, documentId, segmentId);

            Map<String, Object> result = difyService.updateSegment(knowledgeBaseId, documentId, segmentId, content,
                    keywords).block();
            log.info("Segment updated successfully");

            response.put("success", true);
            response.put("data", result);
            response.put("knowledgeBaseId", knowledgeBaseId);
            response.put("documentId", documentId);
            response.put("segmentId", segmentId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to update segment", e);
            response.put("success", false);
            response.put("message", "Failed to update segment: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 删除文档分段
     * 
     * @param segmentId       分段 ID
     * @param knowledgeBaseId 知识库 ID
     * @param documentId      文档 ID
     * @return 删除结果
     */
    @DeleteMapping("/segments/{segmentId}")
    public ResponseEntity<Map<String, Object>> deleteSegment(
            @PathVariable String segmentId,
            @RequestParam("knowledgeBaseId") String knowledgeBaseId,
            @RequestParam("documentId") String documentId) {
        Map<String, Object> response = new HashMap<>();

        try {
            log.info("Attempting to delete segment from Dify");
            log.info("Knowledge base ID: {}, Document ID: {}, Segment ID: {}", knowledgeBaseId, documentId, segmentId);

            boolean result = difyService.deleteSegment(knowledgeBaseId, documentId, segmentId).block();
            log.info("Segment deleted successfully: {}", result);

            response.put("success", result);
            response.put("message", "Segment deleted successfully");
            response.put("knowledgeBaseId", knowledgeBaseId);
            response.put("documentId", documentId);
            response.put("segmentId", segmentId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to delete segment", e);
            response.put("success", false);
            response.put("message", "Failed to delete segment: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}
