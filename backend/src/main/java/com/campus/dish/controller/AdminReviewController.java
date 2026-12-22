package com.campus.dish.controller;

import com.campus.dish.common.PageResult;
import com.campus.dish.common.Result;
import com.campus.dish.dto.ReportHandleRequest;
import com.campus.dish.dto.ReportVO;
import com.campus.dish.dto.ReviewAuditRequest;
import com.campus.dish.dto.ReviewVO;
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

@Tag(name = "管理端 · 评价审核与举报")
@RequireRole({"ADMIN"})
@RequirePermission("review:audit")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminReviewController {

    private final AdminService adminService;

    @Operation(summary = "评价管理分页，status=0 待审核 1 通过 2 拒绝 3 隐藏")
    @GetMapping("/reviews")
    public Result<PageResult<ReviewVO>> reviews(@RequestParam(required = false) Integer status,
                                                @RequestParam(required = false) Long dishId,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) Integer page,
                                                @RequestParam(required = false) Integer size) {
        return Result.ok(adminService.reviews(status, dishId, keyword, page, size));
    }

    @Operation(summary = "审核评价：status 1 通过 / 2 拒绝")
    @PutMapping("/reviews/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @Valid @RequestBody ReviewAuditRequest request) {
        adminService.auditReview(id, request);
        return Result.ok(null, request.status() == 1 ? "已通过审核" : "已拒绝");
    }

    @Operation(summary = "举报队列，status 0 待处理 1 已处理 2 已驳回")
    @GetMapping("/reports")
    public Result<PageResult<ReportVO>> reports(@RequestParam(required = false) Integer status,
                                                @RequestParam(required = false) Integer page,
                                                @RequestParam(required = false) Integer size) {
        return Result.ok(adminService.reports(status, page, size));
    }

    @Operation(summary = "处理举报：status 1 成立 / 2 驳回（评价类举报成立时自动隐藏评价）")
    @PutMapping("/reports/{id}/handle")
    public Result<Void> handleReport(@PathVariable Long id, @Valid @RequestBody ReportHandleRequest request) {
        adminService.handleReport(id, request);
        return Result.ok(null, request.status() == 1 ? "举报已处理" : "举报已驳回");
    }
}