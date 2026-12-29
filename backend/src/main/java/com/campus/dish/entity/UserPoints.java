package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户美食积分账户：一个用户一条记录，balance 为可用积分，total_earned 决定等级。
 */
@Data
@TableName("user_points")
public class UserPoints {

    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;

    private Integer balance;

    private Integer totalEarned;

    private Integer totalSpent;

    private LocalDateTime updateTime;
}