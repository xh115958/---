package com.campus.dish.controller;

import com.campus.dish.common.Result;
import com.campus.dish.dto.CanteenVO;
import com.campus.dish.dto.StallVO;
import com.campus.dish.security.PublicApi;
import com.campus.dish.service.CanteenService;
import com.campus.dish.service.StallService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "食堂")
@PublicApi
@RestController
@RequestMapping("/api/canteens")
@RequiredArgsConstructor
public class CanteenController {

    private final CanteenService canteenService;
    private final StallService stallService;

    @Operation(summary = "食堂列表（含窗口数、菜品数）")
    @GetMapping
    public Result<List<CanteenVO>> list() {
        return Result.ok(canteenService.listPublic());
    }

    @Operation(summary = "食堂详情")
    @GetMapping("/{id}")
    public Result<CanteenVO> detail(@PathVariable Long id) {
        return Result.ok(canteenService.detail(id));
    }

    @Operation(summary = "某食堂下的窗口列表")
    @GetMapping("/{id}/stalls")
    public Result<List<StallVO>> stalls(@PathVariable Long id) {
        canteenService.detail(id);
        return Result.ok(stallService.listByCanteen(id));
    }
}