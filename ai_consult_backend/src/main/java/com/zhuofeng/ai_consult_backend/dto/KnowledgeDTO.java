package com.zhuofeng.ai_consult_backend.dto;

import java.time.LocalDateTime;

public record KnowledgeDTO(
    Long id,
    String title,
    String content,
    String summary,
    String category,
    String tags,
    String fileType,
    String fileName,
    Long fileSize,
    Integer wordCount,
    String status,
    String source,
    LocalDateTime createTime,
    LocalDateTime updateTime
) {
}
