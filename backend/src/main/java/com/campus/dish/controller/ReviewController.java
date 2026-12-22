package com.campus.dish.controller;

import com.campus.dish.common.PageResult;
import com.campus.dish.common.Result;
import com.campus.dish.dto.ReportCreateRequest;
import com.campus.dish.dto.ReviewCreateRequest;
import com.campus.dish.dto.ReviewVO;
import com.campus.dish.security.PublicApi;
import com.campus.dish.service.ReviewService;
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

import java.util.List;
import java.util.Map;

@Tag(name = "评价")
@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @Operation(summary = "发表评价（提交后状态为待审核）")
    @PostMapping
    public Result<ReviewVO> create(@Valid @RequestBody ReviewCreateRequest request) {
        return Result.ok(reviewService.create(request), "评价已提交，等待管理员审核");
    }

    @Operation(summary = "修改自己的评价（重置为待审核）")
    @PutMapping("/{id}")
    public Result<ReviewVO> update(@PathVariable Long id, @Valid @RequestBody ReviewCreateRequest request) {
        return Result.ok(reviewService.update(id, request), "评价已修改，等待重新审核");
    }

    @Operation(summary = "删除自己的评价")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        reviewService.delete(id);
        return Result.ok(null, "评价已删除");
    }

    @Operation(summary = "全站最新已通过评价（首页「大家都在吃」实时评价流，公开）")
    @PublicApi
    @GetMapping("/feed")
    public Result<List<ReviewVO>> feed(@RequestParam(defaultValue = "6") Integer limit) {
        return Result.ok(reviewService.feed(limit));
    }

    @Operation(summary = "我的评价分页")
    @GetMapping("/mine")
    public Result<PageResult<ReviewVO>> mine(@RequestParam(required = false) Integer page,
                                             @RequestParam(required = false) Integer size,
                                             @RequestParam(required = false) Integer status) {
        return Result.ok(reviewService.mine(page, size, status));
    }

    @Operation(summary = "点赞评价")
    @PostMapping("/{id}/like")
    public Result<Map<String, Object>> like(@PathVariable Long id) {
        return Result.ok(reviewService.like(id));
    }

    @Operation(summary = "取消点赞")
    @DeleteMapping("/{id}/like")
    public Result<Map<String, Object>> unlike(@PathVariable Long id) {
        return Result.ok(reviewService.unlike(id));
    }

    @Operation(summary = "举报评价")
    @PostMapping("/{id}/report")
    public Result<Void> report(@PathVariable Long id, @Valid @RequestBody ReportCreateRequest request) {
        reviewService.report(id, request.reason());
        return Result.ok(null, "举报已提交，管理员会尽快处理");
    }
}