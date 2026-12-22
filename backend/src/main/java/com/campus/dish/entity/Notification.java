package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息通知：type = SYSTEM / REVIEW_AUDIT / MERCHANT_REPLY / REPORT / WORK_ORDER / RESERVATION。
 */
@Data
@TableName("notification")
public class Notification {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String type;

    private String title;

    private String content;

    private String bizType;

    private Long bizId;

    private String link;

    private Integer isRead;

    private LocalDateTime readTime;

    private LocalDateTime createTime;
}