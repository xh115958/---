package com.campus.dish.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 菜品列表筛选参数（GET /api/dishes 的 query 参数绑定对象）。
 */
@Data
public class DishQuery {

    private String keyword;
    private Long canteenId;
    private Long stallId;
    private String category;

    /** 标签 ID，逗号分隔，多标签取交集 */
    private String tagIds;

    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Integer spicyLevel;

    /** score（默认）/ price_asc / price_desc / hot / new */
    private String sort;

    private Integer page = 1;
    private Integer size = 10;

    /** 管理员 / 商家后台使用：允许查询下架菜品；公开列表强制只看上架 */
    private Integer status;
    private Boolean includeOffSale = Boolean.FALSE;

    public int pageNo() {
        return page == null || page < 1 ? 1 : page;
    }

    public int pageSize() {
        if (size == null || size < 1) {
            return 10;
        }
        return Math.min(size, 50);
    }
}