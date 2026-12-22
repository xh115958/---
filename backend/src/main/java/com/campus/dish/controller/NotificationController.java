package com.campus.dish.controller;

import com.campus.dish.common.PageResult;
import com.campus.dish.common.Result;
import com.campus.dish.dto.NotificationVO;
import com.campus.dish.security.AuditLog;
import com.campus.dish.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "消息通知中心")
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "我的通知分页（type：SYSTEM/REVIEW_AUDIT/MERCHANT_REPLY/REPORT/WORK_ORDER/RESERVATION）")
    @GetMapping
    public Result<PageResult<NotificationVO>> page(@RequestParam(required = false) String type,
                                                   @RequestParam(required = false) Integer isRead,
                                                   @RequestParam(required = false) Integer page,
                                                   @RequestParam(required = false) Integer size) {
        return Result.ok(notificationService.page(type, isRead, page, size));
    }

    @Operation(summary = "未读消息数")
    @GetMapping("/unread-count")
    public Result<Map<String, Long>> unreadCount() {
        return Result.ok(Map.of("count", notificationService.unreadCount()));
    }

    @Operation(summary = "标记单条通知已读")
    @AuditLog(module = "消息通知", action = "标记已读", targetType = "NOTIFICATION")
    @PutMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        notificationService.markRead(id);
        return Result.ok();
    }

    @Operation(summary = "全部标记已读")
    @AuditLog(module = "消息通知", action = "全部标记已读", targetType = "NOTIFICATION")
    @PutMapping("/read-all")
    public Result<Map<String, Integer>> markAllRead() {
        return Result.ok(Map.of("updated", notificationService.markAllRead()));
    }
}