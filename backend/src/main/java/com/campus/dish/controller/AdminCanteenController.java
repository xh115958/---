package com.campus.dish.controller;

import com.campus.dish.common.Result;
import com.campus.dish.dto.CanteenRequest;
import com.campus.dish.dto.CanteenVO;
import com.campus.dish.security.RequireRole;
import com.campus.dish.service.CanteenService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "管理端 · 食堂")
@RequireRole({"ADMIN"})
@RestController
@RequestMapping("/api/admin/canteens")
@RequiredArgsConstructor
public class AdminCanteenController {

    private final CanteenService canteenService;

    @Operation(summary = "食堂列表（含停业）")
    @GetMapping
    public Result<List<CanteenVO>> list() {
        return Result.ok(canteenService.listAll());
    }

    @Operation(summary = "新增食堂")
    @PostMapping
    public Result<CanteenVO> create(@Valid @RequestBody CanteenRequest request) {
        return Result.ok(canteenService.create(request), "食堂已新增");
    }

    @Operation(summary = "编辑食堂")
    @PutMapping("/{id}")
    public Result<CanteenVO> update(@PathVariable Long id, @Valid @RequestBody CanteenRequest request) {
        return Result.ok(canteenService.update(id, request), "食堂已更新");
    }

    @Operation(summary = "删除食堂（存在窗口时不允许删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        canteenService.delete(id);
        return Result.ok(null, "食堂已删除");
    }
}