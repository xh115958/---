package com.campus.dish.controller;

import com.campus.dish.common.PageResult;
import com.campus.dish.common.Result;
import com.campus.dish.dto.DishDetailVO;
import com.campus.dish.dto.DishListVO;
import com.campus.dish.dto.DishQuery;
import com.campus.dish.dto.ReviewVO;
import com.campus.dish.security.PublicApi;
import com.campus.dish.service.DishService;
import com.campus.dish.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "菜品（公开浏览）")
@PublicApi
@RestController
@RequestMapping("/api/dishes")
@RequiredArgsConstructor
public class DishController {

    private final DishService dishService;
    private final ReviewService reviewService;

    @Operation(summary = "菜品分页筛选列表")
    @GetMapping
    public Result<PageResult<DishListVO>> page(@ModelAttribute DishQuery query) {
        return Result.ok(dishService.page(query));
    }

    @Operation(summary = "热销 / 高分榜：type = score | hot | new")
    @GetMapping("/hot")
    public Result<List<DishListVO>> hot(@RequestParam(defaultValue = "score") String type,
                                        @RequestParam(defaultValue = "6") Integer limit) {
        return Result.ok(dishService.hot(type, limit));
    }

    @Operation(summary = "筛选字典：食堂、餐类、标签、辣度、价格区间")
    @GetMapping("/filters")
    public Result<Map<String, Object>> filters() {
        return Result.ok(dishService.filters());
    }

    @Operation(summary = "菜品详情（含标签、评分维度、是否已收藏）")
    @GetMapping("/{id}")
    public Result<DishDetailVO> detail(@PathVariable Long id) {
        return Result.ok(dishService.detail(id));
    }

    @Operation(summary = "菜品评价分页（仅已通过），sort = latest | likes")
    @GetMapping("/{id}/reviews")
    public Result<PageResult<ReviewVO>> reviews(@PathVariable Long id,
                                                @RequestParam(required = false) Integer page,
                                                @RequestParam(required = false) Integer size,
                                                @RequestParam(required = false) String sort) {
        return Result.ok(reviewService.pageByDish(id, page, size, sort));
    }
}