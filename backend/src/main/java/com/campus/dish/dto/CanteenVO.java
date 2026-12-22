package com.campus.dish.dto;

import java.time.LocalTime;

public record CanteenVO(
        Long id,
        String name,
        String address,
        Integer floor,
        LocalTime openTime,
        LocalTime closeTime,
        String coverImg,
        String description,
        Integer sort,
        Integer status,
        long stallCount,
        long dishCount
) {
}