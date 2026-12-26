package com.xm1.churn.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * JWT 登录拦截器：拦截 /api/**（登录、健康检查除外）。
 * 请求头需携带 Authorization: Bearer <token>；
 * 校验通过后把用户信息放进 request attribute，供 Controller 读取。
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    public static final String ATTR_UID = "uid";
    public static final String ATTR_USERNAME = "username";
    public static final String ATTR_NICKNAME = "nickname";
    public static final String ATTR_ROLE = "role";

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    public JwtInterceptor(JwtUtil jwtUtil, ObjectMapper objectMapper) {
        this.jwtUtil = jwtUtil;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        // 浏览器跨域预检请求不带业务 token，直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.regionMatches(true, 0, "Bearer ", 0, 7) || auth.length() <= 7) {
            writeError(response, 401, "未登录：请在请求头携带 Authorization: Bearer <token>");
            return false;
        }
        String token = auth.substring(7).trim();
        try {
            Claims claims = jwtUtil.parse(token);
            Object uid = claims.get("uid");
            request.setAttribute(ATTR_UID, uid instanceof Number n ? n.longValue() : null);
            request.setAttribute(ATTR_USERNAME, claims.getSubject());
            request.setAttribute(ATTR_NICKNAME, claims.get("nickname"));
            request.setAttribute(ATTR_ROLE, claims.get("role"));
            return true;
        } catch (ExpiredJwtException e) {
            writeError(response, 401, "登录已过期，请重新登录");
            return false;
        } catch (JwtException | IllegalArgumentException e) {
            writeError(response, 401, "登录凭证无效，请重新登录");
            return false;
        }
    }

    /** 拦截器直接写回 JSON，与业务接口的错误格式保持一致：{code, message} */
    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", status);
        body.put("message", message);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
