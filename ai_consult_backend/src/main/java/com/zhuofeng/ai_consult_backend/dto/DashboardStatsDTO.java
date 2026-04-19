package com.zhuofeng.ai_consult_backend.dto;

public record DashboardStatsDTO(
    Long userCount,
    Long apiCallCount,
    Long documentCount,
    Long totalWordCount
) {
}
