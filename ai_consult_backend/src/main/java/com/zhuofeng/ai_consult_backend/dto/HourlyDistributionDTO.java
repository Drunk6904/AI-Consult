package com.zhuofeng.ai_consult_backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record HourlyDistributionDTO(
    Integer hour,
    @JsonProperty("count")
    Long messageCount
) {
}
