package com.campus.dish.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 商家回复评价请求体。
 */
public record ReplyRequest(
        @NotBlank(message = "请输入回复内容")
        @Size(max = 500, message = "回复内容最多 500 个字符")
        String content
) {
}