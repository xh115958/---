package com.campus.dish.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record DishDetailVO(
        Long id,
        String name,
        BigDecimal price,
        String coverImg,
        String description,
        String category,
        Integer spicyLevel,
        BigDecimal avgScore,
        BigDecimal scoreTaste,
        BigDecimal scorePrice,
        BigDecimal scoreHygiene,
        Integer reviewCount,
        Integer favoriteCount,
        Integer status,
        Brief canteen,
        Brief stall,
        List<TagVO> tags,
        boolean favorited,
        Long myReviewId,
        LocalDateTime createTime
) {
    public record Brief(Long id, String name) {
    }
}