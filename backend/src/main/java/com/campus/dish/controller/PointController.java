package com.campus.dish.controller;

import com.campus.dish.common.PageResult;
import com.campus.dish.common.Result;
import com.campus.dish.dto.PointLedgerVO;
import com.campus.dish.dto.PointRedeemRequest;
import com.campus.dish.dto.PointRedemptionVO;
import com.campus.dish.dto.PointRewardVO;
import com.campus.dish.dto.PointRuleVO;
import com.campus.dish.dto.PointsLeaderboardVO;
import com.campus.dish.dto.PointsSummaryVO;
import com.campus.dish.security.PublicApi;
import com.campus.dish.service.PointsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "美食积分")
@RestController
@RequestMapping("/api/points")
@RequiredArgsConstructor
public class PointController {

    private final PointsService pointsService;

    @Operation(summary = "我的积分概览（余额、累计获得/消耗、等级与进度）")
    @GetMapping("/summary")
    public Result<PointsSummaryVO> summary() {
        return Result.ok(pointsService.summary());
    }

    @Operation(summary = "我的积分流水（分页，可按 bizType 筛选）")
    @GetMapping("/ledger")
    public Result<PageResult<PointLedgerVO>> ledger(@RequestParam(required = false) Integer page,
                                                    @RequestParam(required = false) Integer size,
                                                    @RequestParam(required = false) String bizType) {
        return Result.ok(pointsService.ledger(page, size, bizType));
    }

    @Operation(summary = "积分规则说明")
    @PublicApi
    @GetMapping("/rules")
    public Result<List<PointRuleVO>> rules() {
        return Result.ok(pointsService.rules());
    }

    @Operation(summary = "积分商城权益列表（登录后返回 affordable 是否可兑换）")
    @PublicApi
    @GetMapping("/rewards")
    public Result<List<PointRewardVO>> rewards() {
        return Result.ok(pointsService.rewards());
    }

    @Operation(summary = "积分兑换权益（扣减积分并生成兑换码）")
    @PostMapping("/redeem")
    public Result<PointRedemptionVO> redeem(@Valid @RequestBody PointRedeemRequest request) {
        return Result.ok(pointsService.redeem(request), "兑换成功");
    }

    @Operation(summary = "我的兑换记录（分页）")
    @GetMapping("/redemptions")
    public Result<PageResult<PointRedemptionVO>> redemptions(@RequestParam(required = false) Integer page,
                                                             @RequestParam(required = false) Integer size) {
        return Result.ok(pointsService.redemptions(page, size));
    }

    @Operation(summary = "美食积分排行榜（按累计获得积分）")
    @PublicApi
    @GetMapping("/leaderboard")
    public Result<List<PointsLeaderboardVO>> leaderboard(@RequestParam(defaultValue = "10") Integer limit) {
        return Result.ok(pointsService.leaderboard(limit));
    }
}