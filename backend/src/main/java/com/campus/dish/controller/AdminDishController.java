package com.campus.dish.controller;

import com.campus.dish.common.PageResult;
import com.campus.dish.common.Result;
import com.campus.dish.dto.DishListVO;
import com.campus.dish.dto.DishQuery;
import com.campus.dish.dto.StatusRequest;
import com.campus.dish.security.RequirePermission;
import com.campus.dish.security.RequireRole;
import com.campus.dish.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理端 · 菜品")
@RequireRole({"ADMIN"})
@RequirePermission("dish:manage")
@RestController
@RequestMapping("/api/admin/dishes")
@RequiredArgsConstructor
public class AdminDishController {

    private final AdminService adminService;

    @Operation(summary = "菜品管理分页（含下架，支持 keyword / canteenId / stallId / status / category）")
    @GetMapping
    public Result<PageResult<DishListVO>> page(@ModelAttribute DishQuery query) {
        return Result.ok(adminService.dishes(query));
    }

    @Operation(summary = "上架 / 下架菜品")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        adminService.updateDishStatus(id, request.status());
        return Result.ok(null, request.status() == 1 ? "已上架" : "已下架");
    }
}