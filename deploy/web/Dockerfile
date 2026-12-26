# ============================================================
# P4 前端镜像（Vue3 构建产物 + Nginx 托管与反向代理）
# 构建上下文：仓库根目录（docker compose 自动使用项目根目录）
#   docker build -f deploy/web/Dockerfile -t churn-web .
# 多阶段构建：Node 打包 dist → Nginx 托管静态文件并把 /api 反代到 backend:8080
# ============================================================

# ---------- 阶段 1：构建前端 ----------
FROM node:22-alpine AS build

WORKDIR /build

# 先拷依赖清单安装（package-lock.json 不变时可复用缓存）
COPY web/package.json web/package-lock.json ./
RUN npm ci --no-audit --no-fund

COPY web/ ./
RUN npm run build

# ---------- 阶段 2：Nginx ----------
FROM nginx:stable-alpine

ENV TZ=Asia/Shanghai

# 站点配置：静态文件 + SPA 回退 + /api 反向代理 + gzip + 安全响应头
COPY deploy/nginx/default.conf /etc/nginx/conf.d/default.conf

# 前端构建产物
COPY --from=build /build/dist /usr/share/nginx/html

EXPOSE 80
