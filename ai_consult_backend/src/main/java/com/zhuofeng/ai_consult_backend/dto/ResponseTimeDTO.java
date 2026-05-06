package com.zhuofeng.ai_consult_backend.dto;

public record ResponseTimeDTO(
        Double avgResponseTimeMs,
        Double minResponseTimeMs,
        Double maxResponseTimeMs,
        Long totalResponses) {
}
