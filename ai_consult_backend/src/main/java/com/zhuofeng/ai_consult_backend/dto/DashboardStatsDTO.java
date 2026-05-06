package com.zhuofeng.ai_consult_backend.dto;

public record DashboardStatsDTO(
    Long userCount,
    Long apiCallCount,
    Long documentCount,
    Long totalWordCount,
    Double userCountTrend,
    Double apiCallCountTrend,
    Double documentCountTrend,
    Double totalWordCountTrend
) {
    public DashboardStatsDTO(Long userCount, Long apiCallCount, Long documentCount, Long totalWordCount) {
        this(userCount, apiCallCount, documentCount, totalWordCount, null, null, null, null);
    }
}
