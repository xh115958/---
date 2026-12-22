package com.campus.dish.controller;

import com.campus.dish.common.PageResult;
import com.campus.dish.common.Result;
import com.campus.dish.dto.WorkOrderConfirmRequest;
import com.campus.dish.dto.WorkOrderCreateRequest;
import com.campus.dish.dto.WorkOrderDetailVO;
import com.campus.dish.dto.WorkOrderLogVO;
import com.campus.dish.dto.WorkOrderRectifyRequest;
import com.campus.dish.dto.WorkOrderRemarkRequest;
import com.campus.dish.dto.WorkOrderStatsVO;
import com.campus.dish.dto.WorkOrderVO;
import com.campus.dish.security.AuditLog;
import com.campus.dish.security.RequireRole;
import com.campus.dish.service.WorkOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "食安/整改工单")
@RequireRole({"ADMIN", "CANTEEN_MANAGER", "MERCHANT"})
@RestController
@RequestMapping("/api/workorders")
@RequiredArgsConstructor
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    @Operation(summary = "工单分页（按数据权限过滤：ADMIN=全部，CANTEEN_MANAGER=本食堂，MERCHANT=本窗口）")
    @GetMapping
    public Result<PageResult<WorkOrderVO>> page(@RequestParam(required = false) String status,
                                                @RequestParam(required = false) String type,
                                                @RequestParam(required = false) String severity,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) Boolean overdueOnly,
                                                @RequestParam(required = false) Integer page,
                                                @RequestParam(required = false) Integer size) {
        return Result.ok(workOrderService.page(status, type, severity, keyword, overdueOnly, page, size));
    }

    @Operation(summary = "工单统计（当前数据权限范围内）")
    @GetMapping("/stats")
    public Result<WorkOrderStatsVO> stats() {
        return Result.ok(workOrderService.stats());
    }

    @Operation(summary = "工单详情（含状态流转日志）")
    @GetMapping("/{id}")
    public Result<WorkOrderDetailVO> detail(@PathVariable Long id) {
        return Result.ok(workOrderService.detail(id));
    }

    @Operation(summary = "工单流转日志")
    @GetMapping("/{id}/logs")
    public Result<List<WorkOrderLogVO>> logs(@PathVariable Long id) {
        return Result.ok(workOrderService.logs(id));
    }

    @Operation(summary = "人工创建整改工单（ADMIN / CANTEEN_MANAGER）")
    @AuditLog(module = "整改工单", action = "创建工单", targetType = "WORK_ORDER")
    @PostMapping
    public Result<WorkOrderVO> create(@Valid @RequestBody WorkOrderCreateRequest request) {
        return Result.ok(workOrderService.createManual(request), "工单已创建");
    }

    @Operation(summary = "开始处理：PENDING → PROCESSING")
    @AuditLog(module = "整改工单", action = "开始处理工单", targetType = "WORK_ORDER")
    @PostMapping("/{id}/start")
    public Result<WorkOrderVO> start(@PathVariable Long id,
                                     @Valid @RequestBody(required = false) WorkOrderRemarkRequest request) {
        return Result.ok(workOrderService.start(id, request == null ? null : request.remark()), "已开始处理");
    }

    @Operation(summary = "提交整改：PROCESSING → RECTIFIED")
    @AuditLog(module = "整改工单", action = "提交整改", targetType = "WORK_ORDER")
    @PostMapping("/{id}/rectify")
    public Result<WorkOrderVO> rectify(@PathVariable Long id, @Valid @RequestBody WorkOrderRectifyRequest request) {
        return Result.ok(workOrderService.rectify(id, request), "整改措施已提交");
    }

    @Operation(summary = "验收：accepted=true → CONFIRMED；accepted=false 退回 PROCESSING")
    @AuditLog(module = "整改工单", action = "验收工单", targetType = "WORK_ORDER")
    @PostMapping("/{id}/confirm")
    public Result<WorkOrderVO> confirm(@PathVariable Long id, @Valid @RequestBody WorkOrderConfirmRequest request) {
        return Result.ok(workOrderService.confirm(id, request), Boolean.TRUE.equals(request.accepted()) ? "验收通过" : "已退回整改");
    }

    @Operation(summary = "关闭归档 → CLOSED")
    @AuditLog(module = "整改工单", action = "关闭工单", targetType = "WORK_ORDER")
    @PostMapping("/{id}/close")
    public Result<WorkOrderVO> close(@PathVariable Long id,
                                     @Valid @RequestBody(required = false) WorkOrderRemarkRequest request) {
        return Result.ok(workOrderService.close(id, request == null ? null : request.remark()), "工单已关闭");
    }

    @Operation(summary = "手动触发一次超时工单扫描（演示/测试用）")
    @RequireRole({"ADMIN"})
    @AuditLog(module = "整改工单", action = "扫描超时工单", targetType = "WORK_ORDER")
    @PostMapping("/scan-timeout")
    public Result<Map<String, Integer>> scanTimeout() {
        return Result.ok(Map.of("escalated", workOrderService.scanOverdue()), "扫描完成");
    }
}