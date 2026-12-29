package com.campus.dish.dto;

/**
 * 美食积分排行榜条目（只展示昵称与头像，不暴露学号/手机号）。
 */
public record PointsLeaderboardVO(
        Integer rank,
        String nickname,
        String avatar,
        Integer totalEarned,
        Integer level,
        String levelName,
        Boolean me
) {
}