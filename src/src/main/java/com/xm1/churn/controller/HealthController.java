package com.xm1.churn.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 健康检查：确认服务在线 + 数据库可连通。
 * GET /api/health
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("status", "ok");
        resp.put("service", "churn-backend");
        try {
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            Long customers = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM customer", Long.class);
            resp.put("database", "ok");
            resp.put("customers", customers);
        } catch (Exception e) {
            resp.put("database", "error");
            resp.put("databaseMessage", e.getMessage());
        }
        resp.put("time", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return resp;
    }
}
