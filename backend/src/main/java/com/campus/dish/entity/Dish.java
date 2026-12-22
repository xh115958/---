package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 菜品。avgScore / scoreTaste / scorePrice / scoreHygiene / reviewCount / favoriteCount
 * 是冗余统计字段，审核通过、隐藏、删除评价或收藏变化时由 StatsSyncService 重算。
 */
@Data
@TableName("dish")
public class Dish {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long stallId;

    private Long canteenId;

    private String name;

    private BigDecimal price;

    private String coverImg;

    private String description;

    /** 主食 / 荤菜 / 素菜 / 汤品 / 饮品 / 小吃 */
    private String category;

    /** 0 不辣 1 微辣 2 中辣 3 重辣 */
    private Integer spicyLevel;

    private BigDecimal avgScore;

    private BigDecimal scoreTaste;

    private BigDecimal scorePrice;

    private BigDecimal scoreHygiene;

    private Integer reviewCount;

    private Integer favoriteCount;

    /** 1 上架 0 下架 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}