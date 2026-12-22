package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 菜品评价。一个用户对一个菜品只能有一条主评价（uk_user_dish）。
 * status：0 待审核 1 通过 2 拒绝 3 隐藏。
 */
@Data
@TableName("review")
public class Review {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long dishId;

    private Integer scoreTaste;

    private Integer scorePrice;

    private Integer scoreHygiene;

    private BigDecimal scoreOverall;

    private String content;

    /** 1 匿名 0 实名 */
    private Integer isAnonymous;

    private Integer likeCount;

    private Integer status;

    private String auditRemark;

    private LocalDateTime auditTime;

    /** 商家回复内容（一个评价最多一条回复） */
    private String reply;

    private LocalDateTime replyTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}