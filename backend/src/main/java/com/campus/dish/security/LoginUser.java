package com.campus.dish.security;

/**
 * 登录态上下文中的用户信息。
 */
public record LoginUser(Long id, String username, String nickname, String role) {
}