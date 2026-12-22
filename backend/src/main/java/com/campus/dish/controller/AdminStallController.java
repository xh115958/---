package com.campus.dish.controller;

import com.campus.dish.common.Result;
import com.campus.dish.dto.StallRequest;
import com.campus.dish.dto.StallVO;
import com.campus.dish.security.RequireRole;
import com.campus.dish.service.StallService;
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

@Tag(name = "管理端 · 窗口")
@RequireRole({"ADMIN"})
@RestController
@RequestMapping("/api/admin/stalls")
@RequiredArgsConstructor
public class AdminStallController {

    private final StallService stallService;

    @Operation(summary = "窗口列表")
    @GetMapping
    public Result<List<StallVO>> list(@RequestParam(required = false) Long canteenId,
                                      @RequestParam(required = false) String keyword) {
        return Result.ok(stallService.listAll(canteenId, keyword));
    }

    @Operation(summary = "新增窗口")
    @PostMapping
    public Result<StallVO> create(@Valid @RequestBody StallRequest request) {
        return Result.ok(stallService.create(request), "窗口已新增");
    }

    @Operation(summary = "编辑窗口")
    @PutMapping("/{id}")
    public Result<StallVO> update(@PathVariable Long id, @Valid @RequestBody StallRequest request) {
        return Result.ok(stallService.update(id, request), "窗口已更新");
    }

    @Operation(summary = "删除窗口（存在菜品时不允许删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        stallService.delete(id);
        return Result.ok(null, "窗口已删除");
    }
}