package com.campus.dish.dto;

/**
 * 推荐条目：菜品 + 策略 + 分数 + 推荐理由（可解释）。
 * strategy：CONTENT 内容相似 / CF 协同过滤 / HOT 热门兜底 / RULE 规则推荐。
 */
public record RecommendItemVO(
        DishListVO dish,
        String strategy,
        double score,
        String reason
) {
}