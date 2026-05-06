package com.zhuofeng.ai_consult_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "document_process_task")
public class DocumentProcessTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_id", nullable = false, unique = true, length = 64)
    private String taskId;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "file_type", length = 50)
    private String fileType;

    @Column(nullable = false, length = 20)
    private String status = "pending";

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    private Integer progress = 0;

    @Column(name = "result_data", columnDefinition = "TEXT")
    private String resultData;

    @Column(name = "metadata", columnDefinition = "TEXT")
    private String metadata;

    @Column(name = "progress_message", length = 500)
    private String progressMessage;

    @Column(name = "target_knowledge_base_id", length = 64)
    private String targetKnowledgeBaseId;

    @Column(name = "target_knowledge_base_name", length = 255)
    private String targetKnowledgeBaseName;

    @Column(name = "dify_document_id", length = 64)
    private String difyDocumentId;

    @Column(name = "table_config", columnDefinition = "TEXT")
    private String tableConfig;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }

    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public Integer getProgress() { return progress; }
    public void setProgress(Integer progress) { this.progress = progress; }

    public String getResultData() { return resultData; }
    public void setResultData(String resultData) { this.resultData = resultData; }

    public String getMetadata() { return metadata; }
    public void setMetadata(String metadata) { this.metadata = metadata; }

    public String getProgressMessage() { return progressMessage; }
    public void setProgressMessage(String progressMessage) { this.progressMessage = progressMessage; }

    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getTargetKnowledgeBaseId() { return targetKnowledgeBaseId; }
    public void setTargetKnowledgeBaseId(String targetKnowledgeBaseId) { this.targetKnowledgeBaseId = targetKnowledgeBaseId; }

    public String getTargetKnowledgeBaseName() { return targetKnowledgeBaseName; }
    public void setTargetKnowledgeBaseName(String targetKnowledgeBaseName) { this.targetKnowledgeBaseName = targetKnowledgeBaseName; }

    public String getDifyDocumentId() { return difyDocumentId; }
    public void setDifyDocumentId(String difyDocumentId) { this.difyDocumentId = difyDocumentId; }

    public String getTableConfig() { return tableConfig; }
    public void setTableConfig(String tableConfig) { this.tableConfig = tableConfig; }
}
