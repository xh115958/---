package com.campus.dish.security;

import com.campus.dish.common.BusinessException;
import com.campus.dish.service.PermissionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;
    private final PermissionService permissionService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        HandlerMethod handlerMethod = handler instanceof HandlerMethod hm ? hm : null;
        boolean publicApi = isPublic(handlerMethod);
        RequireRole requireRole = findRequireRole(handlerMethod);
        RequirePermission requirePermission = findRequirePermission(handlerMethod);

        String token = resolveToken(request.getHeader(HEADER));
        if (!StringUtils.hasText(token)) {
            if (publicApi && requireRole == null && requirePermission == null) {
                return true;
            }
            throw BusinessException.unauthorized("未登录或登录已过期");
        }

        LoginUser user;
        try {
            user = jwtUtil.parse(token);
        } catch (BusinessException e) {
            // 公开接口带了过期/无效 token 时降级为匿名访问，不打断页面
            if (publicApi && requireRole == null && requirePermission == null) {
                return true;
            }
            throw e;
        }

        UserContext.set(user);

        if (requireRole != null && Arrays.stream(requireRole.value()).noneMatch(r -> r.equals(user.role()))) {
            throw BusinessException.forbidden("没有访问权限");
        }
        if (requirePermission != null && !permissionService.hasPermission(user.role(), requirePermission.value())) {
            throw BusinessException.forbidden("缺少权限：" + requirePermission.value());
        }
        return true;
    }

    private boolean isPublic(HandlerMethod handlerMethod) {
        if (handlerMethod == null) {
            return false;
        }
        return handlerMethod.getMethodAnnotation(PublicApi.class) != null
                || handlerMethod.getBeanType().getAnnotation(PublicApi.class) != null;
    }

    private RequireRole findRequireRole(HandlerMethod handlerMethod) {
        if (handlerMethod == null) {
            return null;
        }
        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        return requireRole;
    }

    private RequirePermission findRequirePermission(HandlerMethod handlerMethod) {
        if (handlerMethod == null) {
            return null;
        }
        RequirePermission permission = handlerMethod.getMethodAnnotation(RequirePermission.class);
        if (permission == null) {
            permission = handlerMethod.getBeanType().getAnnotation(RequirePermission.class);
        }
        return permission;
    }

    private String resolveToken(String header) {
        if (!StringUtils.hasText(header)) {
            return null;
        }
        String token = header.startsWith(PREFIX) ? header.substring(PREFIX.length()).trim() : header.trim();
        return StringUtils.hasText(token) ? token : null;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }
}