package com.zhuofeng.ai_consult_backend.dto;

import java.time.LocalDateTime;

public record ChatMessageDTO(
    Long id,
    Long userId,
    String role,
    String content,
    String tokens,
    Integer hitKnowledgeId,
    String clientIp,
    String userAgent,
    LocalDateTime createTime
) {
}
