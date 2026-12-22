package com.campus.dish.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RoleUpdateRequest(
        @Pattern(regexp = "ALL|CANTEEN|STALL|SELF", message = "dataScope 只能为 ALL/CANTEEN/STALL/SELF")
        String dataScope,

        @Size(max = 200, message = "角色说明过长")
        String description,

        Integer status
) {
}