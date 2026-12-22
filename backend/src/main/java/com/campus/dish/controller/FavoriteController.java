package com.campus.dish.controller;

import com.campus.dish.service.FavoriteService;
import com.campus.dish.common.PageResult;
import com.campus.dish.common.Result;
import com.campus.dish.dto.DishListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "收藏")
@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    @Operation(summary = "我的收藏分页")
    @GetMapping
    public Result<PageResult<DishListVO>> page(@RequestParam(required = false) Integer page,
                                               @RequestParam(required = false) Integer size) {
        return Result.ok(favoriteService.page(page, size));
    }

    @Operation(summary = "收藏菜品")
    @PostMapping("/{dishId}")
    public Result<Void> add(@PathVariable Long dishId) {
        favoriteService.add(dishId);
        return Result.ok(null, "收藏成功");
    }

    @Operation(summary = "取消收藏")
    @DeleteMapping("/{dishId}")
    public Result<Void> remove(@PathVariable Long dishId) {
        favoriteService.remove(dishId);
        return Result.ok(null, "已取消收藏");
    }
}