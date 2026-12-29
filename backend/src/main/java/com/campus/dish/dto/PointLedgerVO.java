package com.campus.dish.dto;

import java.time.LocalDateTime;

/**
 * 积分流水条目。
 */
public record PointLedgerVO(
        Long id,
        String bizType,
        String bizTypeName,
        Integer changeAmount,
        Integer balanceAfter,
        String description,
        LocalDateTime createTime
) {
}