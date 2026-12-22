package com.campus.dish.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiChatRequest(
        @NotBlank(message = "请输入问题")
        @Size(max = 500, message = "问题不能超过 500 字")
        String message,

        @Size(max = 50, message = "sessionId 过长")
        String sessionId
) {
}