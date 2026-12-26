package com.xm1.churn.security;

import com.xm1.churn.entity.SysUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具：签发与校验。使用 HS256（密钥来自 application.yml 的 app.jwt.secret）。
 */
@Component
public class JwtUtil {

    private final SecretKey key;
    private final long expireMillis;

    public JwtUtil(@Value("${app.jwt.secret}") String secret,
                   @Value("${app.jwt.expire-hours}") long expireHours) {
        // hmacShaKeyFor 要求密钥至少 256 位（32 字节），secret 配置已满足
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMillis = expireHours * 3600_000L;
    }

    /** 为登录成功的用户签发 token：sub=用户名，附带 uid / nickname / role。 */
    public String generate(SysUser user) {
        Date now = new Date();
        return Jwts.builder()
                .subject(user.getUsername())
                .claim("uid", user.getId())
                .claim("nickname", user.getNickname())
                .claim("role", user.getRole())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expireMillis))
                .signWith(key)
                .compact();
    }

    /** 校验并解析 token；过期抛 ExpiredJwtException，篡改/格式错误抛 JwtException。 */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** token 有效期（秒），返回给前端展示 / 计算刷新时间。 */
    public long getExpireSeconds() {
        return expireMillis / 1000;
    }
}
