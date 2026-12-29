package com.campus.dish.dto;

/**
 * 积分商城权益；affordable 表示当前登录用户积分是否足够（未登录恒为 false）。
 */
public record PointRewardVO(
        Long id,
        String name,
        String description,
        Integer costPoints,
        String rewardType,
        Integer stock,
        Boolean affordable
) {
}