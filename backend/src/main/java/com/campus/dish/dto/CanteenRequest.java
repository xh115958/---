package com.campus.dish.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

public record CanteenRequest(
        @NotBlank(message = "请输入食堂名称")
        @Size(max = 50, message = "食堂名称最多 50 个字符")
        String name,

        @Size(max = 100, message = "地址最多 100 个字符")
        String address,

        @Min(value = 1, message = "楼层不正确")
        @Max(value = 50, message = "楼层不正确")
        Integer floor,

        LocalTime openTime,

        LocalTime closeTime,

        @Size(max = 255, message = "封面图地址过长")
        String coverImg,

        @Size(max = 255, message = "简介最多 255 个字符")
        String description,

        Integer sort,

        @Min(value = 0, message = "状态只能为 0 或 1")
        @Max(value = 1, message = "状态只能为 0 或 1")
        Integer status
) {
}