package com.zhuofeng.ai_consult_backend.dto;

public record AnalyticsOverviewDTO(
    Long totalQueries,
    Long uniqueUsers,
    Double avgConfidence,
    Double humanTransferRate
) {
}
