package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.dish.dto.RecommendAnalyticsVO;
import com.campus.dish.dto.RecommendDailyVO;
import com.campus.dish.dto.RecommendStrategyStatVO;
import com.campus.dish.dto.RecommendTopDishVO;
import com.campus.dish.entity.Dish;
import com.campus.dish.entity.RecommendLog;
import com.campus.dish.mapper.DishMapper;
import com.campus.dish.mapper.RecommendLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 推荐效果评估：基于 recommend_log 的曝光（strategy != FEEDBACK）与点击（clicked = 1）埋点计算 CTR。
 */
@Service
@RequiredArgsConstructor
public class RecommendAnalyticsService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final List<String> STRATEGY_ORDER = List.of("CONTENT", "CF", "HOT", "RULE");

    private final RecommendLogMapper recommendLogMapper;
    private final DishMapper dishMapper;

    public RecommendAnalyticsVO analytics(Integer days) {
        int n = (days == null || days < 1 || days > 90) ? 7 : days;
        LocalDate start = LocalDate.now().minusDays(n - 1L);
        List<RecommendLog> logs = recommendLogMapper.selectList(Wrappers.<RecommendLog>lambdaQuery()
                .ge(RecommendLog::getCreateTime, start.atStartOfDay())
                .orderByAsc(RecommendLog::getCreateTime)
                .orderByAsc(RecommendLog::getId));

        List<RecommendLog> exposures = logs.stream()
                .filter(l -> l.getStrategy() != null && !"FEEDBACK".equals(l.getStrategy()))
                .toList();
        long feedbackCount = logs.stream().filter(l -> "FEEDBACK".equals(l.getStrategy())).count();
        long dislikeCount = logs.stream()
                .filter(l -> "FEEDBACK".equals(l.getStrategy()) && l.getScore() != null && l.getScore() < 0)
                .count();

        long impressions = exposures.size();
        long clicks = exposures.stream().filter(l -> l.getClicked() != null && l.getClicked() == 1).count();
        Set<Long> users = exposures.stream().map(RecommendLog::getUserId).filter(java.util.Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        // 按策略
        Map<String, long[]> byStrategy = new LinkedHashMap<>();
        for (String s : STRATEGY_ORDER) {
            byStrategy.put(s, new long[2]);
        }
        for (RecommendLog l : exposures) {
            long[] arr = byStrategy.computeIfAbsent(l.getStrategy(), k -> new long[2]);
            arr[0]++;
            if (l.getClicked() != null && l.getClicked() == 1) {
                arr[1]++;
            }
        }
        List<RecommendStrategyStatVO> strategies = new ArrayList<>();
        for (Map.Entry<String, long[]> e : byStrategy.entrySet()) {
            strategies.add(new RecommendStrategyStatVO(e.getKey(), e.getValue()[0], e.getValue()[1],
                    pct(e.getValue()[1], e.getValue()[0])));
        }

        // 按天
        Map<String, long[]> byDay = new HashMap<>();
        for (int i = 0; i < n; i++) {
            byDay.put(start.plusDays(i).format(DAY), new long[2]);
        }
        for (RecommendLog l : exposures) {
            if (l.getCreateTime() == null) {
                continue;
            }
            String key = l.getCreateTime().toLocalDate().format(DAY);
            long[] arr = byDay.get(key);
            if (arr == null) {
                continue;
            }
            arr[0]++;
            if (l.getClicked() != null && l.getClicked() == 1) {
                arr[1]++;
            }
        }
        List<RecommendDailyVO> trend = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            String key = start.plusDays(i).format(DAY);
            long[] arr = byDay.getOrDefault(key, new long[2]);
            trend.add(new RecommendDailyVO(key, arr[0], arr[1], pct(arr[1], arr[0])));
        }

        // 按菜品 Top
        Map<Long, long[]> byDish = new HashMap<>();
        for (RecommendLog l : exposures) {
            long[] arr = byDish.computeIfAbsent(l.getDishId(), k -> new long[2]);
            arr[0]++;
            if (l.getClicked() != null && l.getClicked() == 1) {
                arr[1]++;
            }
        }
        List<Map.Entry<Long, long[]>> sortedDishes = byDish.entrySet().stream()
                .sorted(Comparator.<Map.Entry<Long, long[]>>comparingLong(e -> -e.getValue()[1])
                        .thenComparingLong(e -> -e.getValue()[0])
                        .thenComparing(Map.Entry::getKey))
                .limit(8)
                .toList();
        List<Long> dishIds = sortedDishes.stream().map(Map.Entry::getKey).toList();
        Map<Long, String> dishNames = dishIds.isEmpty() ? Map.of()
                : dishMapper.selectBatchIds(dishIds).stream()
                .collect(Collectors.toMap(Dish::getId, Dish::getName, (a, b) -> a));
        List<RecommendTopDishVO> topDishes = new ArrayList<>();
        for (Map.Entry<Long, long[]> e : sortedDishes) {
            topDishes.add(new RecommendTopDishVO(e.getKey(), dishNames.getOrDefault(e.getKey(), "未知菜品"),
                    e.getValue()[0], e.getValue()[1], pct(e.getValue()[1], e.getValue()[0])));
        }

        return new RecommendAnalyticsVO(impressions, clicks, pct(clicks, impressions), feedbackCount, dislikeCount,
                users.size(), strategies, trend, topDishes);
    }

    private double pct(long part, long total) {
        if (total <= 0) {
            return 0.0;
        }
        return Math.round(part * 1000.0 / total) / 10.0;
    }
}