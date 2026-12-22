package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.dish.entity.Stall;
import com.campus.dish.entity.SysRole;
import com.campus.dish.entity.User;
import com.campus.dish.mapper.StallMapper;
import com.campus.dish.mapper.SysRoleMapper;
import com.campus.dish.mapper.UserMapper;
import com.campus.dish.security.LoginUser;
import com.campus.dish.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 数据权限解析：
 *   ALL     ADMIN，可访问全部数据
 *   CANTEEN CANTEEN_MANAGER，仅能访问 user.canteen_id 所属食堂的数据
 *   STALL   MERCHANT，仅能访问自己名下窗口的数据
 *   SELF    STUDENT，仅能访问本人数据
 */
@Service
@RequiredArgsConstructor
public class DataScopeService {

    private final UserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final StallMapper stallMapper;

    public record DataScope(String scope, Long userId, Long canteenId, Set<Long> stallIds) {

        public boolean canAccessCanteen(Long targetCanteenId) {
            if ("ALL".equals(scope)) {
                return true;
            }
            if ("CANTEEN".equals(scope)) {
                return canteenId != null && canteenId.equals(targetCanteenId);
            }
            return false;
        }
    }

    public DataScope current() {
        LoginUser loginUser = UserContext.require();
        return resolve(loginUser);
    }

    public DataScope resolve(LoginUser loginUser) {
        User user = userMapper.selectById(loginUser.id());
        String scope = defaultScope(loginUser.role());
        SysRole role = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getCode, loginUser.role()));
        if (role != null && role.getDataScope() != null) {
            scope = role.getDataScope();
        }
        Long canteenId = user != null ? user.getCanteenId() : null;
        Set<Long> stallIds = new LinkedHashSet<>();
        if ("STALL".equals(scope)) {
            for (Stall stall : stallMapper.selectList(Wrappers.<Stall>lambdaQuery().eq(Stall::getOwnerId, loginUser.id()))) {
                stallIds.add(stall.getId());
            }
        }
        return new DataScope(scope, loginUser.id(), canteenId, stallIds);
    }

    private String defaultScope(String role) {
        if ("ADMIN".equals(role)) {
            return "ALL";
        }
        if ("CANTEEN_MANAGER".equals(role)) {
            return "CANTEEN";
        }
        if ("MERCHANT".equals(role)) {
            return "STALL";
        }
        return "SELF";
    }
}