package com.campus.dish.controller;

import com.campus.dish.common.Result;
import com.campus.dish.dto.PublicStatsVO;
import com.campus.dish.security.PublicApi;
import com.campus.dish.service.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 公开的平台概览（首页、登录页展示，无需登录）。
 */
@Tag(name = "公开 · 平台统计")
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class PublicStatsController {

    private final StatsService statsService;

    @PublicApi
    @Operation(summary = "平台概览：食堂数、窗口数、菜品数、用户数、评价数、平均分、好评率")
    @GetMapping("/public")
    public Result<PublicStatsVO> publicStats() {
        return Result.ok(statsService.publicStats());
    }
}