package com.zhuofeng.ai_consult_backend.dto;

import java.util.List;

public record CategorizedQuestionsDTO(
        String category,
        Long count,
        Double percentage,
        List<String> sampleQuestions) {
}
