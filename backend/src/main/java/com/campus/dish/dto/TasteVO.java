package com.campus.dish.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record TasteVO(
        Long userId,
        Integer spicyPref,
        BigDecimal priceMin,
        BigDecimal priceMax,
        List<TagVO> preferTags,
        BigDecimal avgScoreGiven,
        Integer reviewCount,
        LocalDateTime updateTime
) {
}