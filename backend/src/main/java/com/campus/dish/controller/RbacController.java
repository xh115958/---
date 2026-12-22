package com.campus.dish.controller;

import com.campus.dish.common.Result;
import com.campus.dish.dto.PermissionVO;
import com.campus.dish.dto.RolePermissionUpdateRequest;
import com.campus.dish.dto.RoleUpdateRequest;
import com.campus.dish.dto.RoleVO;
import com.campus.dish.security.AuditLog;
import com.campus.dish.security.RequirePermission;
import com.campus.dish.security.RequireRole;
import com.campus.dish.service.RbacService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "管理端 · RBAC 角色权限")
@RequireRole({"ADMIN"})
@RestController
@RequestMapping("/api/admin/rbac")
@RequiredArgsConstructor
public class RbacController {

    private final RbacService rbacService;

    @Operation(summary = "角色列表（含数据权限范围、用户数、权限编码）")
    @RequirePermission("rbac:manage")
    @GetMapping("/roles")
    public Result<List<RoleVO>> roles() {
        return Result.ok(rbacService.roles());
    }

    @Operation(summary = "权限点列表")
    @RequirePermission("rbac:manage")
    @GetMapping("/permissions")
    public Result<List<PermissionVO>> permissions() {
        return Result.ok(rbacService.permissions());
    }

    @Operation(summary = "保存角色权限矩阵")
    @RequirePermission("rbac:manage")
    @AuditLog(module = "角色权限", action = "配置角色权限", targetType = "RBAC")
    @PutMapping("/roles/{code}/permissions")
    public Result<Void> updatePermissions(@PathVariable String code,
                                          @Valid @RequestBody RolePermissionUpdateRequest request) {
        rbacService.updateRolePermissions(code, request);
        return Result.ok(null, "权限已保存");
    }

    @Operation(summary = "调整角色数据权限范围 / 说明 / 状态")
    @RequirePermission("rbac:manage")
    @AuditLog(module = "角色权限", action = "调整角色", targetType = "RBAC")
    @PutMapping("/roles/{code}")
    public Result<Void> updateRole(@PathVariable String code, @Valid @RequestBody RoleUpdateRequest request) {
        rbacService.updateRole(code, request);
        return Result.ok(null, "角色已更新");
    }
}