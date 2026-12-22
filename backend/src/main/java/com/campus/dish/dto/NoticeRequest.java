package com.campus.dish.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record NoticeRequest(
        @NotBlank(message = "请输入标题")
        @Size(max = 100, message = "标题最多 100 个字符")
        String title,

        @Size(max = 1000, message = "正文最多 1000 个字符")
        String content,

        @Size(max = 255, message = "图片地址过长")
        String coverImg,

        @Pattern(regexp = "NOTICE|BANNER", message = "type 只能为 NOTICE 或 BANNER")
        String type,

        Integer sort,

        @Min(value = 0, message = "状态只能为 0 或 1")
        @Max(value = 1, message = "状态只能为 0 或 1")
        Integer status
) {
}