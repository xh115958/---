package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.dish.common.BusinessException;
import com.campus.dish.dto.PermissionVO;
import com.campus.dish.dto.RolePermissionUpdateRequest;
import com.campus.dish.dto.RoleUpdateRequest;
import com.campus.dish.dto.RoleVO;
import com.campus.dish.entity.SysPermission;
import com.campus.dish.entity.SysRole;
import com.campus.dish.entity.SysRolePermission;
import com.campus.dish.entity.User;
import com.campus.dish.mapper.SysPermissionMapper;
import com.campus.dish.mapper.SysRoleMapper;
import com.campus.dish.mapper.SysRolePermissionMapper;
import com.campus.dish.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * RBAC 管理：角色权限矩阵查看/保存、角色数据权限范围调整。
 */
@Service
@RequiredArgsConstructor
public class RbacService {

    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final UserMapper userMapper;
    private final PermissionService permissionService;

    public List<RoleVO> roles() {
        List<SysRole> roles = roleMapper.selectList(Wrappers.<SysRole>lambdaQuery().orderByAsc(SysRole::getId));
        List<SysPermission> permissions = permissionMapper.selectList(
                Wrappers.<SysPermission>lambdaQuery().orderByAsc(SysPermission::getSort).orderByAsc(SysPermission::getId));
        Map<Long, String> idToCode = new HashMap<>();
        for (SysPermission p : permissions) {
            idToCode.put(p.getId(), p.getCode());
        }
        Map<Long, List<String>> codesByRoleId = new HashMap<>();
        for (SysRolePermission link : rolePermissionMapper.selectList(null)) {
            String code = idToCode.get(link.getPermissionId());
            if (code != null) {
                codesByRoleId.computeIfAbsent(link.getRoleId(), k -> new ArrayList<>()).add(code);
            }
        }
        List<User> users = userMapper.selectList(Wrappers.<User>lambdaQuery().select(User::getRole));
        Map<String, Long> userCounts = new HashMap<>();
        for (User u : users) {
            if (u.getRole() != null) {
                userCounts.merge(u.getRole(), 1L, Long::sum);
            }
        }
        List<RoleVO> result = new ArrayList<>();
        for (SysRole r : roles) {
            List<String> codes = codesByRoleId.getOrDefault(r.getId(), List.of()).stream()
                    .sorted((a, b) -> {
                        SysPermission pa = permissions.stream().filter(p -> p.getCode().equals(a)).findFirst().orElse(null);
                        SysPermission pb = permissions.stream().filter(p -> p.getCode().equals(b)).findFirst().orElse(null);
                        return Integer.compare(pa == null || pa.getSort() == null ? 0 : pa.getSort(),
                                pb == null || pb.getSort() == null ? 0 : pb.getSort());
                    })
                    .toList();
            result.add(new RoleVO(r.getId(), r.getCode(), r.getName(), r.getDescription(), r.getDataScope(),
                    r.getBuiltin(), r.getStatus(), userCounts.getOrDefault(r.getCode(), 0L), codes));
        }
        return result;
    }

    public List<PermissionVO> permissions() {
        return permissionMapper.selectList(Wrappers.<SysPermission>lambdaQuery()
                        .orderByAsc(SysPermission::getSort).orderByAsc(SysPermission::getId))
                .stream()
                .map(p -> new PermissionVO(p.getId(), p.getCode(), p.getName(), p.getModule(), p.getDescription(), p.getSort()))
                .toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateRolePermissions(String roleCode, RolePermissionUpdateRequest req) {
        SysRole role = requireRole(roleCode);
        Set<String> codes = new LinkedHashSet<>();
        if (req.permissionCodes() != null) {
            for (String c : req.permissionCodes()) {
                if (StringUtils.hasText(c)) {
                    codes.add(c.trim());
                }
            }
        }
        List<SysPermission> all = permissionMapper.selectList(null);
        Map<String, SysPermission> byCode = new HashMap<>();
        for (SysPermission p : all) {
            byCode.put(p.getCode(), p);
        }
        List<Long> ids = new ArrayList<>();
        for (String code : codes) {
            SysPermission p = byCode.get(code);
            if (p == null) {
                throw BusinessException.of("存在无效权限编码：" + code);
            }
            ids.add(p.getId());
        }
        // 防止把自己锁死：ADMIN 角色必须保留角色权限管理权限
        if ("ADMIN".equals(role.getCode()) && !codes.contains("rbac:manage")) {
            throw BusinessException.of("ADMIN 角色必须保留 rbac:manage 权限，避免系统无法管理权限");
        }
        rolePermissionMapper.delete(Wrappers.<SysRolePermission>lambdaQuery()
                .eq(SysRolePermission::getRoleId, role.getId()));
        for (Long permissionId : ids) {
            SysRolePermission link = new SysRolePermission();
            link.setRoleId(role.getId());
            link.setPermissionId(permissionId);
            rolePermissionMapper.insert(link);
        }
        permissionService.evict(role.getCode());
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateRole(String roleCode, RoleUpdateRequest req) {
        SysRole role = requireRole(roleCode);
        if (req.dataScope() != null) {
            if ("ADMIN".equals(role.getCode()) && !"ALL".equals(req.dataScope())) {
                throw BusinessException.of("系统管理员的数据权限必须为 ALL");
            }
            role.setDataScope(req.dataScope());
        }
        if (req.description() != null) {
            role.setDescription(req.description());
        }
        if (req.status() != null) {
            if ("ADMIN".equals(role.getCode()) && req.status() == 0) {
                throw BusinessException.of("不能停用系统管理员角色");
            }
            role.setStatus(req.status());
        }
        roleMapper.updateById(role);
    }

    private SysRole requireRole(String code) {
        SysRole role = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getCode, code));
        if (role == null) {
            throw BusinessException.notFound("角色不存在");
        }
        return role;
    }
}