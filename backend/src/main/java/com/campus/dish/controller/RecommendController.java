package com.campus.dish.controller;

import com.campus.dish.common.Result;
import com.campus.dish.dto.DishListVO;
import com.campus.dish.dto.FeedbackRequest;
import com.campus.dish.dto.HomeVO;
import com.campus.dish.dto.RecommendItemVO;
import com.campus.dish.security.PublicApi;
import com.campus.dish.service.RecommendService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "推荐")
@RestController
@RequestMapping("/api/recommend")
@RequiredArgsConstructor
public class RecommendController {

    private final RecommendService recommendService;

    @Operation(summary = "首页聚合：为你推荐 + 高分榜 + 热销榜 + 公告（未登录降级为热门）")
    @PublicApi
    @GetMapping("/home")
    public Result<HomeVO> home() {
        return Result.ok(recommendService.home());
    }

    @Operation(summary = "猜你喜欢（带 strategy 与 reason，冷启动自动降级为 HOT）")
    @GetMapping("/for-you")
    public Result<List<RecommendItemVO>> forYou(@RequestParam(defaultValue = "6") Integer size) {
        return Result.ok(recommendService.forYou(size));
    }

    @Operation(summary = "相似菜品（详情页看了又看）")
    @PublicApi
    @GetMapping("/similar/{dishId}")
    public Result<List<DishListVO>> similar(@PathVariable Long dishId,
                                            @RequestParam(defaultValue = "4") Integer limit) {
        return Result.ok(recommendService.similar(dishId, limit));
    }

    @Operation(summary = "推荐反馈埋点：action = CLICK | DISLIKE")
    @PostMapping("/feedback")
    public Result<Void> feedback(@Valid @RequestBody FeedbackRequest request) {
        recommendService.feedback(request);
        return Result.ok(null, "反馈已记录");
    }
}