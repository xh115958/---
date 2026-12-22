package com.campus.dish.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ReviewCreateRequest(
        @NotNull(message = "缺少菜品 ID")
        Long dishId,

        @NotNull(message = "请给口味打分")
        @Min(value = 1, message = "评分范围为 1-5")
        @Max(value = 5, message = "评分范围为 1-5")
        Integer scoreTaste,

        @NotNull(message = "请给性价比打分")
        @Min(value = 1, message = "评分范围为 1-5")
        @Max(value = 5, message = "评分范围为 1-5")
        Integer scorePrice,

        @NotNull(message = "请给卫生打分")
        @Min(value = 1, message = "评分范围为 1-5")
        @Max(value = 5, message = "评分范围为 1-5")
        Integer scoreHygiene,

        @Size(max = 500, message = "评价内容最多 500 个字符")
        String content,

        @Min(value = 0, message = "isAnonymous 只能为 0 或 1")
        @Max(value = 1, message = "isAnonymous 只能为 0 或 1")
        Integer isAnonymous,

        @Size(max = 9, message = "最多上传 9 张图片")
        List<String> images
) {
}