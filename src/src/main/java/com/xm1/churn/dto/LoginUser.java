package com.xm1.churn.dto;

/**
 * 返回给前端的用户信息（不含密码）。
 */
public record LoginUser(Long id, String username, String nickname, String role) {
}
