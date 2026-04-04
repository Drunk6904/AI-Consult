package com.zhuofeng.ai_consult_backend.dto;

import java.time.LocalDateTime;
import java.util.List;

public record UserDTO(
    Long id,
    String username,
    String email,
    String phone,
    String nickname,
    String avatar,
    Boolean enabled,
    LocalDateTime createTime,
    LocalDateTime updateTime,
    List<String> roles,
    List<String> permissions
) {
}
