package com.campus.dish.controller;

import com.campus.dish.common.PageResult;
import com.campus.dish.common.Result;
import com.campus.dish.dto.DishListVO;
import com.campus.dish.dto.DishQuery;
import com.campus.dish.dto.StallVO;
import com.campus.dish.security.PublicApi;
import com.campus.dish.service.DishService;
import com.campus.dish.service.StallService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "窗口")
@PublicApi
@RestController
@RequestMapping("/api/stalls")
@RequiredArgsConstructor
public class StallController {

    private final StallService stallService;
    private final DishService dishService;

    @Operation(summary = "窗口详情")
    @GetMapping("/{id}")
    public Result<StallVO> detail(@PathVariable Long id) {
        return Result.ok(stallService.detail(id));
    }

    @Operation(summary = "窗口下菜品（复用菜品筛选参数）")
    @GetMapping("/{id}/dishes")
    public Result<PageResult<DishListVO>> dishes(@PathVariable Long id, @ModelAttribute DishQuery query) {
        stallService.detail(id);
        query.setStallId(id);
        return Result.ok(dishService.page(query));
    }
}