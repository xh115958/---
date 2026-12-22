package com.campus.dish.dto;

import java.util.List;

/**
 * 首页聚合数据：为你推荐 + 高分榜 + 热销榜 + 公告。
 */
public record HomeVO(
        List<RecommendItemVO> forYou,
        List<DishListVO> highScore,
        List<DishListVO> hot,
        List<NoticeVO> notices
) {
}