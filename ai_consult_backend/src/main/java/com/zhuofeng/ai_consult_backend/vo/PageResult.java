package com.zhuofeng.ai_consult_backend.vo;

import java.util.List;

public record PageResult<T>(
    List<T> content,
    Long total,
    Integer page,
    Integer size,
    Integer totalPages
) {
    public static <T> PageResult<T> of(List<T> content, Long total, Integer page, Integer size) {
        int totalPages = (int) Math.ceil((double) total / size);
        return new PageResult<>(content, total, page, size, totalPages);
    }
}
