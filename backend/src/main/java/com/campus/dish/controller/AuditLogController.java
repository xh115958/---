package com.campus.dish.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.dish.common.PageResult;
import com.campus.dish.common.Result;
import com.campus.dish.entity.SysAuditLog;
import com.campus.dish.mapper.SysAuditLogMapper;
import com.campus.dish.security.RequirePermission;
import com.campus.dish.security.RequireRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理端 · 操作审计日志")
@RequireRole({"ADMIN"})
@RestController
@RequestMapping("/api/admin/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final SysAuditLogMapper auditLogMapper;

    @Operation(summary = "审计日志分页（按时间倒序，可按模块/关键字/结果过滤）")
    @RequirePermission("auditlog:view")
    @GetMapping
    public Result<PageResult<SysAuditLog>> page(@RequestParam(required = false) String module,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) Integer status,
                                                @RequestParam(required = false) Integer page,
                                                @RequestParam(required = false) Integer size) {
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : Math.min(size, 100);
        LambdaQueryWrapper<SysAuditLog> wrapper = Wrappers.<SysAuditLog>lambdaQuery()
                .eq(StringUtils.hasText(module), SysAuditLog::getModule, module)
                .eq(status != null, SysAuditLog::getStatus, status)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(SysAuditLog::getUsername, keyword).or()
                        .like(SysAuditLog::getNickname, keyword).or()
                        .like(SysAuditLog::getAction, keyword).or()
                        .like(SysAuditLog::getPath, keyword))
                .orderByDesc(SysAuditLog::getCreateTime)
                .orderByDesc(SysAuditLog::getId);
        Page<SysAuditLog> p = auditLogMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return Result.ok(PageResult.of(p));
    }
}