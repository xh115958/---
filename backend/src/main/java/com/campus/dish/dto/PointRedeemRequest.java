package com.campus.dish.dto;

import jakarta.validation.constraints.NotNull;

public record PointRedeemRequest(
        @NotNull(message = "缺少权益ID")
        Long rewardId
) {
}