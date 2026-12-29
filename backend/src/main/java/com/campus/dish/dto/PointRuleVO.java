package com.campus.dish.dto;

/**
 * 积分规则说明（前端「积分规则」展示用，规则与后端常量保持一致）。
 */
public record PointRuleVO(
        String code,
        String title,
        String description,
        String reward
) {
}