package com.xm1.churn.controller;

import com.xm1.churn.dto.LoginRequest;
import com.xm1.churn.dto.LoginUser;
import com.xm1.churn.security.JwtInterceptor;
import com.xm1.churn.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 认证接口：
 * POST /api/auth/login  登录，返回 JWT
 * GET  /api/auth/me     当前登录用户（需带 token，用于验证拦截器）
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @GetMapping("/me")
    public Map<String, Object> me(HttpServletRequest request) {
        LoginUser user = new LoginUser(
                (Long) request.getAttribute(JwtInterceptor.ATTR_UID),
                (String) request.getAttribute(JwtInterceptor.ATTR_USERNAME),
                (String) request.getAttribute(JwtInterceptor.ATTR_NICKNAME),
                (String) request.getAttribute(JwtInterceptor.ATTR_ROLE));
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("user", user);
        return resp;
    }
}
