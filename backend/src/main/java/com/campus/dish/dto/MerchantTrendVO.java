package com.campus.dish.dto;

/**
 * 商家经营看板：单日好评率与评价数。
 */
public record MerchantTrendVO(
        String date,
        long count,
        double rate
) {
}