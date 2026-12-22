package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户口味画像，注册时初始化一条默认记录。
 */
@Data
@TableName("user_taste")
public class UserTaste {

    @TableId(type = IdType.INPUT)
    private Long userId;

    private Integer spicyPref;

    private BigDecimal priceMin;

    private BigDecimal priceMax;

    private String preferTags;

    private BigDecimal avgScoreGiven;

    private Integer reviewCount;

    private LocalDateTime updateTime;
}