package com.campus.dish.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标注在 Controller 方法上，为审计日志提供更清晰的模块/动作名称；
 * 未标注的写操作也会被 AuditLogInterceptor 按路径自动归类记录。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditLog {

    String module();

    String action();

    String targetType() default "";
}