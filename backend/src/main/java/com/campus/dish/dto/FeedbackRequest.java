package com.campus.dish.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 推荐反馈埋点：action 为 CLICK（点击）或 DISLIKE（不感兴趣）。
 */
public record FeedbackRequest(
        @NotNull(message = "缺少菜品 ID")
        Long dishId,

        @NotBlank(message = "缺少反馈动作")
        @Pattern(regexp = "CLICK|DISLIKE", message = "action 只能为 CLICK 或 DISLIKE")
        String action,

        @Size(max = 20, message = "strategy 过长")
        String strategy
) {
}