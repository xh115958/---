package com.campus.dish.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;
import java.util.List;

public record TasteUpdateRequest(
        @Min(value = 0, message = "辣度偏好取值为 0-3")
        @Max(value = 3, message = "辣度偏好取值为 0-3")
        Integer spicyPref,

        @DecimalMin(value = "0.00", message = "价格不能为负")
        BigDecimal priceMin,

        @DecimalMin(value = "0.00", message = "价格不能为负")
        BigDecimal priceMax,

        List<Long> preferTagIds
) {
}