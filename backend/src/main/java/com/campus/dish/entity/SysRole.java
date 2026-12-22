package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统角色（RBAC）。code 与 user.role 对应；
 * dataScope 控制数据权限：ALL 全部 / CANTEEN 本食堂 / STALL 本窗口 / SELF 仅本人。
 */
@Data
@TableName("sys_role")
public class SysRole {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;

    private String name;

    private String description;

    private String dataScope;

    private Integer builtin;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}