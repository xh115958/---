package com.campus.dish.controller;

import com.campus.dish.common.PageResult;
import com.campus.dish.common.Result;
import com.campus.dish.dto.DishListVO;
import com.campus.dish.dto.DishSaveRequest;
import com.campus.dish.dto.MerchantStatsVO;
import com.campus.dish.dto.MerchantTrendVO;
import com.campus.dish.dto.ReplyRequest;
import com.campus.dish.dto.ReviewVO;
import com.campus.dish.dto.StallVO;
import com.campus.dish.dto.StatusRequest;
import com.campus.dish.security.RequireRole;
import com.campus.dish.service.MerchantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "商家端")
@RequireRole({"MERCHANT"})
@RestController
@RequestMapping("/api/merchant")
@RequiredArgsConstructor
public class MerchantController {

    private final MerchantService merchantService;

    @Operation(summary = "我的窗口列表")
    @GetMapping("/stalls")
    public Result<List<StallVO>> stalls() {
        return Result.ok(merchantService.myStalls());
    }

    @Operation(summary = "我的菜品分页（含下架）")
    @GetMapping("/dishes")
    public Result<PageResult<DishListVO>> dishes(@RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) Integer status,
                                                 @RequestParam(required = false) Integer page,
                                                 @RequestParam(required = false) Integer size) {
        return Result.ok(merchantService.pageDishes(keyword, status, page, size));
    }

    @Operation(summary = "新增菜品")
    @PostMapping("/dishes")
    public Result<DishListVO> createDish(@Valid @RequestBody DishSaveRequest request) {
        return Result.ok(merchantService.createDish(request), "菜品已新增");
    }

    @Operation(summary = "编辑菜品")
    @PutMapping("/dishes/{id}")
    public Result<DishListVO> updateDish(@PathVariable Long id, @Valid @RequestBody DishSaveRequest request) {
        return Result.ok(merchantService.updateDish(id, request), "菜品已更新");
    }

    @Operation(summary = "上架 / 下架菜品")
    @PutMapping("/dishes/{id}/status")
    public Result<Void> updateDishStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        merchantService.updateDishStatus(id, request.status());
        return Result.ok(null, request.status() == 1 ? "已上架" : "已下架");
    }

    @Operation(summary = "删除菜品（有评价记录时自动改为下架保留）")
    @DeleteMapping("/dishes/{id}")
    public Result<Map<String, Object>> deleteDish(@PathVariable Long id) {
        boolean removed = merchantService.deleteDish(id);
        return Result.ok(Map.of("removed", removed, "id", String.valueOf(id)),
                removed ? "菜品已删除" : "该菜品已有评价记录，已下架保留");
    }

    @Operation(summary = "本店菜品评价（只读）")
    @GetMapping("/dishes/{id}/reviews")
    public Result<PageResult<ReviewVO>> dishReviews(@PathVariable Long id,
                                                    @RequestParam(required = false) Integer page,
                                                    @RequestParam(required = false) Integer size) {
        return Result.ok(merchantService.dishReviews(id, page, size));
    }

    @Operation(summary = "回复本店评价（再次调用即修改回复）")
    @PutMapping("/reviews/{id}/reply")
    public Result<ReviewVO> replyReview(@PathVariable Long id, @Valid @RequestBody ReplyRequest request) {
        return Result.ok(merchantService.replyReview(id, request.content()), "回复已发布");
    }

    @Operation(summary = "删除本店评价的回复")
    @DeleteMapping("/reviews/{id}/reply")
    public Result<Void> deleteReply(@PathVariable Long id) {
        merchantService.deleteReply(id);
        return Result.ok(null, "回复已删除");
    }

    @Operation(summary = "近 N 天好评率与评价数趋势（默认 7 天）")
    @GetMapping("/trend")
    public Result<List<MerchantTrendVO>> trend(@RequestParam(defaultValue = "7") Integer days) {
        return Result.ok(merchantService.trend(days));
    }

    @Operation(summary = "经营统计：好评率、评价数、热销 Top5")
    @GetMapping("/stats")
    public Result<MerchantStatsVO> stats() {
        return Result.ok(merchantService.stats());
    }
}