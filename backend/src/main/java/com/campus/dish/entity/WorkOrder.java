package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 食安 / 整改工单。状态机：PENDING → PROCESSING → RECTIFIED → CONFIRMED → CLOSED。
 */
@Data
@TableName("work_order")
public class WorkOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private String title;

    /** FOOD_SAFETY / HYGIENE / QUALITY / SERVICE / RECTIFY */
    private String type;

    /** REVIEW / REPORT / MANUAL */
    private String source;

    private Long sourceId;

    private Long canteenId;

    private Long stallId;

    private Long dishId;

    private String description;

    /** LOW / MEDIUM / HIGH / CRITICAL */
    private String severity;

    /** PENDING / PROCESSING / RECTIFIED / CONFIRMED / CLOSED */
    private String status;

    private Long assigneeId;

    private Long handlerId;

    private LocalDateTime deadline;

    private String measure;

    private String resultRemark;

    private Integer escalateLevel;

    private Integer escalated;

    private Long createdBy;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private LocalDateTime handledAt;

    private LocalDateTime closedAt;
}