package com.campus.dish.dto;

import java.time.LocalDateTime;

public record AiMessageVO(
        Long id,
        String role,
        String content,
        LocalDateTime createTime
) {
}