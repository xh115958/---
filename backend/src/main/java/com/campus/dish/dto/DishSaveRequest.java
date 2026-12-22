package com.campus.dish.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商家 / 管理员新增或编辑菜品。
 */
public record DishSaveRequest(
        Long stallId,

        @NotBlank(message = "请输入菜品名称")
        @Size(max = 50, message = "菜品名称最多 50 个字符")
        String name,

        @NotNull(message = "请输入价格")
        @DecimalMin(value = "0.00", message = "价格不能为负")
        @Digits(integer = 6, fraction = 2, message = "价格格式不正确")
        BigDecimal price,

        @Size(max = 255, message = "图片地址过长")
        String coverImg,

        @Size(max = 500, message = "描述最多 500 个字符")
        String description,

        @Size(max = 30, message = "餐类最多 30 个字符")
        String category,

        @Min(value = 0, message = "辣度取值为 0-3")
        @Max(value = 3, message = "辣度取值为 0-3")
        Integer spicyLevel,

        List<Long> tagIds,

        @Min(value = 0, message = "状态只能为 0 或 1")
        @Max(value = 1, message = "状态只能为 0 或 1")
        Integer status
) {
}