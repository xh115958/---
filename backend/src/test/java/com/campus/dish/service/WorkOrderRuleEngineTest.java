package com.campus.dish.service;

import com.campus.dish.entity.Review;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class WorkOrderRuleEngineTest {

    private Review review(String content, String overall, int hygiene) {
        Review r = new Review();
        r.setId(1L);
        r.setContent(content);
        r.setScoreOverall(new BigDecimal(overall));
        r.setScoreHygiene(hygiene);
        return r;
    }

    @Test
    void criticalFoodSafetyKeywordShouldCreateCriticalOrder() {
        WorkOrderRuleEngine.Trigger t = WorkOrderRuleEngine.evaluate(review("吃完拉肚子，怀疑食物中毒", "1.00", 1));
        assertNotNull(t);
        assertEquals("FOOD_SAFETY", t.type());
        assertEquals("CRITICAL", t.severity());
    }

    @Test
    void foreignObjectKeywordShouldCreateHighSeverityOrder() {
        WorkOrderRuleEngine.Trigger t = WorkOrderRuleEngine.evaluate(review("饭里吃出一根头发", "3.50", 3));
        assertNotNull(t);
        assertEquals("FOOD_SAFETY", t.type());
        assertEquals("HIGH", t.severity());
    }

    @Test
    void lowOverallScoreShouldCreateQualityOrder() {
        WorkOrderRuleEngine.Trigger t = WorkOrderRuleEngine.evaluate(review("味道很差，不会再来了", "1.80", 4));
        assertNotNull(t);
        assertEquals("QUALITY", t.type());
        assertEquals("MEDIUM", t.severity());
    }

    @Test
    void lowHygieneShouldCreateHygieneOrder() {
        WorkOrderRuleEngine.Trigger t = WorkOrderRuleEngine.evaluate(review("桌子有点黏", "2.80", 2));
        assertNotNull(t);
        assertEquals("HYGIENE", t.type());
    }

    @Test
    void normalReviewShouldNotTriggerOrder() {
        assertNull(WorkOrderRuleEngine.evaluate(review("味道不错，分量也足", "4.50", 5)));
    }

    @Test
    void nullReviewShouldReturnNull() {
        assertNull(WorkOrderRuleEngine.evaluate(null));
    }
}