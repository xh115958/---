package com.campus.dish.security;

import com.campus.dish.entity.SysAuditLog;
import com.campus.dish.mapper.SysAuditLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;

/**
 * 操作审计拦截器：所有 /api 下的写操作（POST / PUT / DELETE / PATCH）都会追加一条审计日志。
 * 不读取请求体，避免把密码等敏感信息写入日志；业务异常按 HTTP 状态码记为失败。
 *
 * 注册顺序在 JwtInterceptor 之后，afterCompletion 先于 JwtInterceptor 执行，因此能拿到 UserContext。
 */
@Component
@RequiredArgsConstructor
public class AuditLogInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AuditLogInterceptor.class);
    private static final String START_ATTR = "auditStartAt";
    public static final String ATTR_ERROR_CODE = "auditErrorCode";
    public static final String ATTR_ERROR_MSG = "auditErrorMsg";
    private static final Set<String> WRITE_METHODS = Set.of("POST", "PUT", "DELETE", "PATCH");

    private final SysAuditLogMapper auditLogMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (WRITE_METHODS.contains(request.getMethod().toUpperCase(Locale.ROOT))) {
            request.setAttribute(START_ATTR, System.currentTimeMillis());
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Object start = request.getAttribute(START_ATTR);
        if (start == null) {
            return;
        }
        try {
            String method = request.getMethod().toUpperCase(Locale.ROOT);
            String path = request.getRequestURI();
            AuditLogMeta meta = resolveMeta(request, handler, path, method);

            SysAuditLog entry = new SysAuditLog();
            LoginUser user = UserContext.get();
            if (user != null) {
                entry.setUserId(user.id());
                entry.setUsername(user.username());
                entry.setNickname(user.nickname());
                entry.setRole(user.role());
            }
            entry.setModule(meta.module());
            entry.setAction(meta.action());
            entry.setMethod(method);
            entry.setPath(path.length() > 250 ? path.substring(0, 250) : path);
            entry.setTargetType(StringUtils.hasText(meta.targetType()) ? meta.targetType() : null);
            entry.setTargetId(extractTargetId(path));
            String detail = method + " " + path + (StringUtils.hasText(request.getQueryString()) ? "?" + request.getQueryString() : "");
            entry.setDetail(detail.length() > 500 ? detail.substring(0, 500) : detail);
            entry.setIp(resolveIp(request));
            Object auditError = request.getAttribute(ATTR_ERROR_CODE);
            boolean failed = ex != null || response.getStatus() >= 400 || auditError != null;
            entry.setStatus(failed ? 0 : 1);
            String error = ex != null ? ex.getMessage()
                    : (request.getAttribute(ATTR_ERROR_MSG) != null ? String.valueOf(request.getAttribute(ATTR_ERROR_MSG))
                    : (failed ? "HTTP " + response.getStatus() : null));
            if (error != null) {
                entry.setErrorMsg(error.length() > 250 ? error.substring(0, 250) : error);
            }
            long startMs = start instanceof Long l ? l : (start instanceof Number n ? n.longValue() : System.currentTimeMillis());
            entry.setDurationMs((int) Math.max(0, System.currentTimeMillis() - startMs));
            entry.setCreateTime(LocalDateTime.now());
            auditLogMapper.insert(entry);
        } catch (Exception e) {
            log.warn("写入审计日志失败（不影响主流程）：{}", e.getMessage());
        }
    }

    private record AuditLogMeta(String module, String action, String targetType) {
    }

    private AuditLogMeta resolveMeta(HttpServletRequest request, Object handler, String path, String method) {
        if (handler instanceof HandlerMethod hm) {
            AuditLog annotation = hm.getMethodAnnotation(AuditLog.class);
            if (annotation == null) {
                annotation = hm.getBeanType().getAnnotation(AuditLog.class);
            }
            if (annotation != null) {
                return new AuditLogMeta(annotation.module(), annotation.action(), annotation.targetType());
            }
        }
        return new AuditLogMeta(inferModule(path), inferAction(path, method), inferTargetType(path));
    }

    private String inferModule(String path) {
        if (path.contains("/admin/rbac")) return "角色权限";
        if (path.contains("/admin/audit-logs")) return "审计日志";
        if (path.contains("/admin/stats")) return "数据看板";
        if (path.contains("/admin/reports")) return "举报处理";
        if (path.contains("/admin/reviews")) return "评价审核";
        if (path.contains("/admin/users")) return "用户管理";
        if (path.contains("/admin/dishes")) return "菜品管理";
        if (path.contains("/workorders")) return "整改工单";
        if (path.contains("/notifications")) return "消息通知";
        if (path.contains("/recommend")) return "推荐";
        if (path.contains("/reviews")) return "评价";
        if (path.contains("/favorites")) return "收藏";
        if (path.contains("/ai")) return "AI助手";
        if (path.contains("/files")) return "文件";
        if (path.contains("/merchant")) return "商家中心";
        if (path.contains("/auth")) return "认证";
        if (path.contains("/canteens")) return "食堂";
        if (path.contains("/stalls")) return "窗口";
        if (path.contains("/notices")) return "公告";
        if (path.contains("/dishes")) return "菜品";
        if (path.contains("/users")) return "用户";
        return "其他";
    }

    private String inferAction(String path, String method) {
        if (path.endsWith("/audit")) return "审核评价";
        if (path.endsWith("/reply")) return "回复评价";
        if (path.endsWith("/reset-password")) return "重置密码";
        if (path.contains("/rbac/roles/") && path.endsWith("/permissions")) return "配置角色权限";
        if (path.contains("/rbac/roles/") && "PUT".equals(method)) return "调整角色";
        if (path.endsWith("/status")) return "更新状态";
        if (path.endsWith("/handle")) return "处理举报";
        if (path.endsWith("/start")) return "开始处理工单";
        if (path.endsWith("/rectify")) return "提交整改";
        if (path.endsWith("/confirm")) return "验收工单";
        if (path.endsWith("/close")) return "关闭工单";
        if (path.endsWith("/scan-timeout")) return "手动扫描超时工单";
        if (path.endsWith("/read-all")) return "全部标记已读";
        if (path.endsWith("/read")) return "标记已读";
        if (path.endsWith("/feedback")) return "提交推荐反馈";
        if (path.endsWith("/upload")) return "上传文件";
        if (path.endsWith("/login")) return "登录";
        if (path.endsWith("/register")) return "注册";
        if (path.endsWith("/like")) return "DELETE".equals(method) ? "取消点赞" : "点赞";
        if (path.endsWith("/chat")) return "AI对话";
        if (path.endsWith("/taste")) return "更新口味偏好";
        if (path.endsWith("/password")) return "修改密码";
        return switch (method) {
            case "POST" -> "新增/提交";
            case "PUT", "PATCH" -> "修改";
            case "DELETE" -> "删除";
            default -> method;
        };
    }

    private String inferTargetType(String path) {
        if (path.contains("/reviews")) return "REVIEW";
        if (path.contains("/dishes")) return "DISH";
        if (path.contains("/users")) return "USER";
        if (path.contains("/workorders")) return "WORK_ORDER";
        if (path.contains("/notifications")) return "NOTIFICATION";
        if (path.contains("/rbac")) return "RBAC";
        if (path.contains("/reports")) return "REPORT";
        if (path.contains("/recommend")) return "RECOMMEND";
        return null;
    }

    private String extractTargetId(String path) {
        if (!StringUtils.hasText(path)) {
            return null;
        }
        String[] segments = path.split("/");
        for (int i = segments.length - 1; i >= 0; i--) {
            if (segments[i].matches("\\d+")) {
                return segments[i];
            }
        }
        return null;
    }

    private String resolveIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            int comma = forwarded.indexOf(',');
            String ip = comma > 0 ? forwarded.substring(0, comma) : forwarded;
            return ip.trim().length() > 50 ? ip.trim().substring(0, 50) : ip.trim();
        }
        String ip = request.getRemoteAddr();
        if (ip == null) {
            return null;
        }
        return ip.length() > 50 ? ip.substring(0, 50) : ip;
    }
}