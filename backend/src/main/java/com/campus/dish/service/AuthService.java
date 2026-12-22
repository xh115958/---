package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.dish.common.BusinessException;
import com.campus.dish.dto.ChangePasswordRequest;
import com.campus.dish.dto.LoginRequest;
import com.campus.dish.dto.LoginResponse;
import com.campus.dish.dto.RegisterRequest;
import com.campus.dish.dto.UserVO;
import com.campus.dish.entity.User;
import com.campus.dish.entity.UserTaste;
import com.campus.dish.mapper.UserMapper;
import com.campus.dish.mapper.UserTasteMapper;
import com.campus.dish.security.JwtUtil;
import com.campus.dish.security.LoginUser;
import com.campus.dish.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final UserTasteMapper userTasteMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public LoginResponse login(LoginRequest request) {
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, request.username()));

        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException(401, "账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw BusinessException.forbidden("账号已被禁用，请联系管理员");
        }

        LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), user.getNickname(), user.getRole());
        return new LoginResponse(jwtUtil.generate(loginUser), UserVO.from(user));
    }

    /**
     * 注册只开放学生角色，商家与管理员由管理员后台创建。
     */
    @Transactional(rollbackFor = Exception.class)
    public UserVO register(RegisterRequest request) {
        Long exists = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, request.username()));
        if (exists != null && exists > 0) {
            throw BusinessException.conflict("该学号已注册");
        }

        User user = new User();
        user.setUsername(request.username());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setNickname(request.nickname());
        user.setPhone(request.phone());
        user.setRole("STUDENT");
        user.setStatus(1);
        userMapper.insert(user);

        UserTaste taste = new UserTaste();
        taste.setUserId(user.getId());
        taste.setSpicyPref(1);
        taste.setPriceMin(new BigDecimal("5.00"));
        taste.setPriceMax(new BigDecimal("20.00"));
        taste.setPreferTags("");
        taste.setAvgScoreGiven(new BigDecimal("4.00"));
        taste.setReviewCount(0);
        userTasteMapper.insert(taste);

        return UserVO.from(userMapper.selectById(user.getId()));
    }

    public UserVO currentUser() {
        LoginUser loginUser = UserContext.require();
        User user = userMapper.selectById(loginUser.id());
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        return UserVO.from(user);
    }

    public void changePassword(ChangePasswordRequest request) {
        LoginUser loginUser = UserContext.require();
        User user = userMapper.selectById(loginUser.id());
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        if (!passwordEncoder.matches(request.oldPassword(), user.getPassword())) {
            throw BusinessException.of("原密码不正确");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw BusinessException.of("新密码不能与原密码相同");
        }

        User update = new User();
        update.setId(user.getId());
        update.setPassword(passwordEncoder.encode(request.newPassword()));
        userMapper.updateById(update);
    }
}