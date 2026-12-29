package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 美食积分流水：只追加。(user_id, biz_type, biz_id) 唯一，保证同一业务事件只记一次。
 */
@Data
@TableName("point_ledger")
public class PointLedger {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String bizType;

    private Long bizId;

    private Integer changeAmount;

    private Integer balanceAfter;

    private String description;

    private LocalDateTime createTime;
}