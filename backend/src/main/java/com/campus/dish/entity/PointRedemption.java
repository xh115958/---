package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 积分兑换记录：兑换成功生成兑换码，status 0 待核销 1 已核销。
 */
@Data
@TableName("point_redemption")
public class PointRedemption {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long rewardId;

    private String rewardName;

    private Integer costPoints;

    private String redeemCode;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime usedTime;
}