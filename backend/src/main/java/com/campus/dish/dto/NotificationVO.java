package com.campus.dish.dto;

import java.time.LocalDateTime;

public record NotificationVO(
        Long id,
        String type,
        String title,
        String content,
        String bizType,
        Long bizId,
        String link,
        Integer isRead,
        LocalDateTime readTime,
        LocalDateTime createTime
) {
}