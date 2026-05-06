package com.zhuofeng.ai_consult_backend.dto;

public record SessionLengthDTO(
        Double avgMessagesPerSession,
        Integer minMessages,
        Integer maxMessages,
        Long totalSessions,
        Double avgSessionDurationMinutes) {
}
