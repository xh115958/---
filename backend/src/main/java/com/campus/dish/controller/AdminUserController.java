package com.campus.dish.controller;

import com.campus.dish.common.PageResult;
import com.campus.dish.common.Result;
import com.campus.dish.dto.StatusRequest;
import com.campus.dish.dto.UserVO;
import com.campus.dish.security.RequirePermission;
import com.campus.dish.security.RequireRole;
import com.campus.dish.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理端 · 用户")
@RequireRole({"ADMIN"})
@RequirePermission("user:manage")
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminService adminService;

    @Operation(summary = "用户列表分页")
    @GetMapping
    public Result<PageResult<UserVO>> list(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) String role,
                                           @RequestParam(required = false) Integer status,
                                           @RequestParam(required = false) Integer page,
                                           @RequestParam(required = false) Integer size) {
        return Result.ok(adminService.users(keyword, role, status, page, size));
    }

    @Operation(summary = "禁用 / 启用用户")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        adminService.updateUserStatus(id, request.status());
        return Result.ok(null, request.status() == 1 ? "已启用" : "已禁用");
    }

    @Operation(summary = "重置用户密码为默认密码 123456")
    @PutMapping("/{id}/reset-password")
    public Result<java.util.Map<String, String>> resetPassword(@PathVariable Long id) {
        String pwd = adminService.resetPassword(id);
        return Result.ok(java.util.Map.of("password", pwd), "密码已重置为 " + pwd);
    }
}