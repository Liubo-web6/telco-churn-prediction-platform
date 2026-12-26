-- P3-1 种子数据：演示账号 admin / 123456（密码存 BCrypt 密文）
-- 执行：mysql -uroot -p < sql/02_seed_user.sql
USE churn_db;
DELETE FROM sys_user;
INSERT INTO sys_user (username, password, nickname, role, enabled)
VALUES ('admin', '$2b$10$JfnR4yRfnDNPWAV8l0u0MuqbFRO3ZAokcC2qkhnntXPZbqDIYX6W.', '系统管理员', 'ADMIN', 1);
