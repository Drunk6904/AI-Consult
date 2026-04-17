package com.zhuofeng.ai_consult_backend.dto;

public record LowConfidenceQuestionDTO(
    String question,
    Double avgConfidence,
    Long count
) {
}
