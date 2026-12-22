package com.campus.dish.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 细粒度权限校验：要求当前登录用户的角色在 RBAC 权限矩阵中拥有指定权限点。
 * 与 {@link RequireRole} 可同时使用，先校验角色再校验权限。
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {

    /** 权限编码，例如 review:audit */
    String value();
}