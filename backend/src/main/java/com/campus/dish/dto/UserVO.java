package com.campus.dish.dto;

import com.campus.dish.entity.User;

import java.time.LocalDateTime;

public record UserVO(
        Long id,
        String username,
        String nickname,
        String avatar,
        String phone,
        String role,
        Integer status,
        LocalDateTime createTime
) {
    public static UserVO from(User user) {
        return new UserVO(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getAvatar(),
                user.getPhone(),
                user.getRole(),
                user.getStatus(),
                user.getCreateTime()
        );
    }
}