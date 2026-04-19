package com.zhuofeng.ai_consult_backend.dto;

import java.time.LocalDateTime;

public record RecentActivityDTO(
    LocalDateTime time,
    String type,
    String description
) {
}
