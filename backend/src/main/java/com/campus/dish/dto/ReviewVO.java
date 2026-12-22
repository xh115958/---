package com.campus.dish.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ReviewVO(
        Long id,
        Long dishId,
        String dishName,
        Long userId,
        String nickname,
        String avatar,
        Integer scoreTaste,
        Integer scorePrice,
        Integer scoreHygiene,
        BigDecimal scoreOverall,
        String content,
        Integer isAnonymous,
        Integer likeCount,
        Boolean liked,
        Integer status,
        String auditRemark,
        LocalDateTime auditTime,
        List<String> images,
        LocalDateTime createTime,
        String reply,
        LocalDateTime replyTime,
        String dishImage,
        BigDecimal dishPrice
) {
}