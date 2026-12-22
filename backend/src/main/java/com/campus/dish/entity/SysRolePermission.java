package com.campus.dish.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_role_permission")
public class SysRolePermission {

    private Long roleId;

    private Long permissionId;

    private LocalDateTime createTime;
}