package com.zhuofeng.ai_consult_backend.dto;

import java.time.LocalDateTime;

public record PermissionDTO(
    Long id,
    String name,
    String code,
    String type,
    String resource,
    String action,
    String description,
    LocalDateTime createTime
) {
}
