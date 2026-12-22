package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作审计日志：所有非 GET 的 /api 写操作由 AuditLogInterceptor 自动落库，只追加不修改。
 */
@Data
@TableName("sys_audit_log")
public class SysAuditLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String username;

    private String nickname;

    private String role;

    private String module;

    private String action;

    private String method;

    private String path;

    private String targetType;

    private String targetId;

    private String detail;

    private String ip;

    /** 1 成功 0 失败 */
    private Integer status;

    private String errorMsg;

    private Integer durationMs;

    private LocalDateTime createTime;
}