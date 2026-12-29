package com.campus.dish.dto;

import java.time.LocalDateTime;

/**
 * 积分兑换记录；redeemCode 为核销凭证。
 */
public record PointRedemptionVO(
        Long id,
        String rewardName,
        Integer costPoints,
        String redeemCode,
        Integer status,
        LocalDateTime createTime,
        LocalDateTime usedTime
) {
}