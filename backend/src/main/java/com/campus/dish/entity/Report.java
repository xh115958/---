package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 举报：targetType 为 REVIEW / DISH / USER；status 0 待处理 1 已处理 2 已驳回。
 */
@Data
@TableName("report")
public class Report {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String targetType;

    private Long targetId;

    private String reason;

    private Integer status;

    private String handleRemark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}