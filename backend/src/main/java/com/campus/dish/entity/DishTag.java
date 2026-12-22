package com.campus.dish.entity;

import lombok.Data;

/**
 * 菜品-标签关联（联合主键，不用 MyBatis-Plus BaseMapper，由 DishTagMapper 注解 SQL 操作）。
 */
@Data
public class DishTag {

    private Long dishId;

    private Long tagId;
}