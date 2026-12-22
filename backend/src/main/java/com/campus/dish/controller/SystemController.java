package com.campus.dish.controller;

import com.campus.dish.common.Result;
import com.campus.dish.dto.CacheStatusVO;
import com.campus.dish.dto.SystemStatusVO;
import com.campus.dish.security.RequirePermission;
import com.campus.dish.security.RequireRole;
import com.campus.dish.service.CacheService;
import com.campus.dish.service.StorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理端 · 系统状态")
@RequireRole({"ADMIN"})
@RestController
@RequestMapping("/api/admin/system")
@RequiredArgsConstructor
public class SystemController {

    private final CacheService cacheService;
    private final StorageService storageService;

    @Operation(summary = "缓存与对象存储运行状态（Redis/local、命中率、存储实现）")
    @RequirePermission("dashboard:view")
    @GetMapping("/status")
    public Result<SystemStatusVO> status() {
        return Result.ok(new SystemStatusVO(cacheService.status(), storageService.configuredType(), storageService.activeProvider()));
    }

    @Operation(summary = "仅缓存状态")
    @RequirePermission("dashboard:view")
    @GetMapping("/cache-status")
    public Result<CacheStatusVO> cacheStatus() {
        return Result.ok(cacheService.status());
    }
}