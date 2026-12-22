package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.dish.entity.SysPermission;
import com.campus.dish.entity.SysRole;
import com.campus.dish.entity.SysRolePermission;
import com.campus.dish.mapper.SysPermissionMapper;
import com.campus.dish.mapper.SysRoleMapper;
import com.campus.dish.mapper.SysRolePermissionMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 角色权限查询（带缓存）：ADMIN / MERCHANT / CANTEEN_MANAGER / STUDENT 的权限点来自 sys_role_permission。
 */
@Service
@RequiredArgsConstructor
public class PermissionService {

    private static final String CACHE_PREFIX = "rbac:perms:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(5);

    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final CacheService cacheService;

    public Set<String> permissionsOf(String roleCode) {
        if (!StringUtils.hasText(roleCode)) {
            return Set.of();
        }
        String key = CACHE_PREFIX + roleCode;
        Set<String> cached = cacheService.get(key, new TypeReference<LinkedHashSet<String>>() {
        });
        if (cached != null) {
            return cached;
        }
        SysRole role = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getCode, roleCode));
        Set<String> codes = new LinkedHashSet<>();
        if (role != null) {
            List<SysRolePermission> links = rolePermissionMapper.selectList(
                    Wrappers.<SysRolePermission>lambdaQuery().eq(SysRolePermission::getRoleId, role.getId()));
            List<Long> permissionIds = links.stream().map(SysRolePermission::getPermissionId).toList();
            if (!permissionIds.isEmpty()) {
                List<SysPermission> permissions = permissionMapper.selectBatchIds(permissionIds);
                permissions.stream()
                        .filter(p -> p.getCode() != null)
                        .sorted((a, b) -> Integer.compare(a.getSort() == null ? 0 : a.getSort(),
                                b.getSort() == null ? 0 : b.getSort()))
                        .forEach(p -> codes.add(p.getCode()));
            }
        }
        cacheService.put(key, new ArrayList<>(codes), CACHE_TTL);
        return codes;
    }

    public boolean hasPermission(String roleCode, String permissionCode) {
        return permissionsOf(roleCode).contains(permissionCode);
    }

    public void evict(String roleCode) {
        cacheService.evict(CACHE_PREFIX + roleCode);
    }

    public void evictAll() {
        cacheService.evictPrefix(CACHE_PREFIX);
    }
}