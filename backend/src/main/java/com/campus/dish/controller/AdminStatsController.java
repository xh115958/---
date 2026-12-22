package com.campus.dish.controller;

import com.campus.dish.common.Result;
import com.campus.dish.dto.OverviewVO;
import com.campus.dish.dto.RankingVO;
import com.campus.dish.dto.RecommendAnalyticsVO;
import com.campus.dish.dto.ScoreDistVO;
import com.campus.dish.dto.TrendPointVO;
import com.campus.dish.security.RequirePermission;
import com.campus.dish.security.RequireRole;
import com.campus.dish.service.RecommendAnalyticsService;
import com.campus.dish.service.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "管理端 · 数据看板")
@RequireRole({"ADMIN"})
@RequirePermission("dashboard:view")
@RestController
@RequestMapping("/api/admin/stats")
@RequiredArgsConstructor
public class AdminStatsController {

    private final StatsService statsService;
    private final RecommendAnalyticsService recommendAnalyticsService;

    @Operation(summary = "看板总览：用户数、菜品数、评价数、今日新增")
    @GetMapping("/overview")
    public Result<OverviewVO> overview() {
        return Result.ok(statsService.overview());
    }

    @Operation(summary = "近 N 天评价趋势")
    @GetMapping("/trend")
    public Result<List<TrendPointVO>> trend(@RequestParam(defaultValue = "7") Integer days) {
        return Result.ok(statsService.trend(days));
    }

    @Operation(summary = "评分分布（1-5 星）")
    @GetMapping("/score-distribution")
    public Result<List<ScoreDistVO>> scoreDistribution() {
        return Result.ok(statsService.scoreDistribution());
    }

    @Operation(summary = "菜品热度排行 Top10")
    @GetMapping("/ranking")
    public Result<List<RankingVO>> ranking(@RequestParam(defaultValue = "10") Integer topN) {
        return Result.ok(statsService.ranking(topN));
    }

    @Operation(summary = "各食堂满意度（口味/性价比/卫生/综合分/好评率）")
    @GetMapping("/canteens")
    public Result<List<com.campus.dish.dto.CanteenSatisfactionVO>> canteens() {
        return Result.ok(statsService.canteenSatisfaction());
    }

    @Operation(summary = "推荐效果评估：曝光、点击、CTR、策略拆解、每日趋势、Top 菜品")
    @RequirePermission("recommend:analytics")
    @GetMapping("/recommend")
    public Result<RecommendAnalyticsVO> recommend(@RequestParam(defaultValue = "7") Integer days) {
        return Result.ok(recommendAnalyticsService.analytics(days));
    }
}