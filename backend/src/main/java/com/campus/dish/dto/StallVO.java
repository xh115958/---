package com.campus.dish.dto;

import java.time.LocalDateTime;

public record StallVO(
        Long id,
        Long canteenId,
        String canteenName,
        Long ownerId,
        String name,
        String description,
        String coverImg,
        Integer status,
        long dishCount,
        LocalDateTime createTime
) {
}