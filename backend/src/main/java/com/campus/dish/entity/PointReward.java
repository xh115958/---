package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 积分商城兑换权益。stock = -1 表示不限量。
 */
@Data
@TableName("point_reward")
public class PointReward {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String description;

    private Integer costPoints;

    /** COUPON / GIFT / BADGE */
    private String rewardType;

    private Integer stock;

    /** 1 上架 0 下架 */
    private Integer status;

    private Integer sort;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}