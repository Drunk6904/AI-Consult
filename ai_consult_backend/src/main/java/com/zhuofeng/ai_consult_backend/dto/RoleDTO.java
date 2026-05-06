package com.zhuofeng.ai_consult_backend.dto;

import java.time.LocalDateTime;
import java.util.List;

public record RoleDTO(
    Long id,
    String name,
    String code,
    String description,
    Boolean enabled,
    LocalDateTime createTime,
    LocalDateTime updateTime,
    List<String> permissions
) {
}
