package com.campus.dish.controller;

import com.campus.dish.common.PageResult;
import com.campus.dish.common.Result;
import com.campus.dish.dto.NoticeRequest;
import com.campus.dish.dto.NoticeVO;
import com.campus.dish.security.RequirePermission;
import com.campus.dish.security.RequireRole;
import com.campus.dish.service.NoticeService;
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

@Tag(name = "管理端 · 公告与轮播")
@RequireRole({"ADMIN"})
@RequirePermission("notice:manage")
@RestController
@RequestMapping("/api/admin/notices")
@RequiredArgsConstructor
public class AdminNoticeController {

    private final NoticeService noticeService;

    @Operation(summary = "公告 / 轮播列表分页")
    @GetMapping
    public Result<PageResult<NoticeVO>> page(@RequestParam(required = false) String type,
                                             @RequestParam(required = false) Integer status,
                                             @RequestParam(required = false) Integer page,
                                             @RequestParam(required = false) Integer size) {
        return Result.ok(noticeService.adminPage(type, status, page, size));
    }

    @Operation(summary = "新增公告 / 轮播")
    @PostMapping
    public Result<NoticeVO> create(@Valid @RequestBody NoticeRequest request) {
        return Result.ok(noticeService.create(request), "已发布");
    }

    @Operation(summary = "编辑公告 / 轮播")
    @PutMapping("/{id}")
    public Result<NoticeVO> update(@PathVariable Long id, @Valid @RequestBody NoticeRequest request) {
        return Result.ok(noticeService.update(id, request), "已更新");
    }

    @Operation(summary = "删除公告 / 轮播")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        noticeService.delete(id);
        return Result.ok(null, "已删除");
    }
}