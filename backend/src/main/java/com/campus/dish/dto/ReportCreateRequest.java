package com.campus.dish.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReportCreateRequest(
        @NotBlank(message = "请填写举报原因")
        @Size(max = 200, message = "举报原因最多 200 个字符")
        String reason
) {
}