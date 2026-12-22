package com.campus.dish.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "请输入学号")
        @Pattern(regexp = "^[0-9A-Za-z]{4,20}$", message = "学号格式不正确，4-20 位字母或数字")
        String username,

        @NotBlank(message = "请输入密码")
        @Size(min = 6, max = 20, message = "密码长度需在 6-20 位之间")
        String password,

        @NotBlank(message = "请输入昵称")
        @Size(max = 20, message = "昵称最多 20 个字符")
        String nickname,

        @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
        String phone
) {
}