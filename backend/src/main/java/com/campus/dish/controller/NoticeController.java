package com.campus.dish.controller;

import com.campus.dish.common.Result;
import com.campus.dish.dto.NoticeVO;
import com.campus.dish.security.PublicApi;
import com.campus.dish.service.NoticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "公告 / 轮播（公开）")
@PublicApi
@RestController
@RequestMapping("/api/notices")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    @Operation(summary = "已发布的公告 / 轮播，type = NOTICE | BANNER")
    @GetMapping
    public Result<List<NoticeVO>> list(@RequestParam(required = false) String type,
                                       @RequestParam(required = false) Integer limit) {
        return Result.ok(noticeService.listPublic(type, limit));
    }
}