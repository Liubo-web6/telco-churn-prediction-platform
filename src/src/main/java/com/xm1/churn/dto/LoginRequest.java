package com.xm1.churn.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求体：{"username":"admin","password":"123456"}
 */
public record LoginRequest(
        @NotBlank(message = "用户名不能为空") String username,
        @NotBlank(message = "密码不能为空") String password
) {
}
