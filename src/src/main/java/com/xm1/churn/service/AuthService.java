package com.xm1.churn.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xm1.churn.dto.LoginRequest;
import com.xm1.churn.dto.LoginUser;
import com.xm1.churn.entity.SysUser;
import com.xm1.churn.exception.BizException;
import com.xm1.churn.mapper.SysUserMapper;
import com.xm1.churn.security.JwtUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录业务：查用户 → BCrypt 校验密码 → 签发 JWT → 记录最后登录时间。
 */
@Service
public class AuthService {

    private final SysUserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(SysUserMapper userMapper, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
    }

    public Map<String, Object> login(LoginRequest req) {
        SysUser user = userMapper.selectOne(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, req.username()));
        // 用户不存在与密码错误返回同一提示，避免账号枚举
        if (user == null || !encoder.matches(req.password(), user.getPassword())) {
            throw new BizException(401, "用户名或密码错误");
        }
        if (user.getEnabled() == null || user.getEnabled() != 1) {
            throw new BizException(403, "账号已被禁用，请联系管理员");
        }
        userMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getId, user.getId())
                .set(SysUser::getLastLoginAt, LocalDateTime.now()));

        String token = jwtUtil.generate(user);
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("token", token);
        resp.put("tokenType", "Bearer");
        resp.put("expiresIn", jwtUtil.getExpireSeconds());
        resp.put("user", new LoginUser(user.getId(), user.getUsername(), user.getNickname(), user.getRole()));
        return resp;
    }
}
