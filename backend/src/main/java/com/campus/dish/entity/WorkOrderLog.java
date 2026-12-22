package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("work_order_log")
public class WorkOrderLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long workOrderId;

    private String action;

    private String fromStatus;

    private String toStatus;

    private Long operatorId;

    private String operatorName;

    private String remark;

    private LocalDateTime createTime;
}