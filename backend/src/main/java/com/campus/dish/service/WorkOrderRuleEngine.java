package com.campus.dish.service;

import com.campus.dish.entity.Review;

import java.util.List;

/**
 * 工单自动触发规则引擎（纯逻辑，便于单元测试）：
 *   1. 评价内容命中食安关键词（异物/拉肚子/过期/变质/发霉/苍蝇/头发等）→ FOOD_SAFETY 工单
 *   2. 综合分 ≤ 2.0 → QUALITY 质量整改工单
 *   3. 卫生分 ≤ 2 且综合分 ≤ 3.0 → HYGIENE 卫生整改工单
 */
public final class WorkOrderRuleEngine {

    public record Trigger(String type, String severity, String title) {
    }

    private static final List<String> CRITICAL_KEYWORDS = List.of(
            "食物中毒", "拉肚子", "腹泻", "呕吐", "进了医院", "急性肠胃炎");
    private static final List<String> FOOD_SAFETY_KEYWORDS = List.of(
            "异物", "头发", "苍蝇", "虫子", "蟑螂", "老鼠", "过期", "变质", "发霉", "馊", "酸臭", "腐烂", "塑料", "钢丝球", "死虫");

    private WorkOrderRuleEngine() {
    }

    public static Trigger evaluate(Review review) {
        if (review == null) {
            return null;
        }
        String content = review.getContent() == null ? "" : review.getContent();
        boolean critical = CRITICAL_KEYWORDS.stream().anyMatch(content::contains);
        boolean foodSafety = FOOD_SAFETY_KEYWORDS.stream().anyMatch(content::contains);
        if (critical || foodSafety) {
            return new Trigger("FOOD_SAFETY", critical ? "CRITICAL" : "HIGH", "食安投诉待核查");
        }
        double overall = review.getScoreOverall() == null ? 5.0 : review.getScoreOverall().doubleValue();
        int hygiene = review.getScoreHygiene() == null ? 5 : review.getScoreHygiene();
        if (overall <= 2.0) {
            return new Trigger("QUALITY", "MEDIUM", "低分评价整改");
        }
        if (hygiene <= 2 && overall <= 3.0) {
            return new Trigger("HYGIENE", "MEDIUM", "卫生评分偏低整改");
        }
        return null;
    }
}