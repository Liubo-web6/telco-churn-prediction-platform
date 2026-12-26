# ============================================================
# P3 业务后端镜像（SpringBoot 3.5 + MyBatis-Plus + JWT）
# 构建上下文：仓库根目录（docker compose 自动使用项目根目录）
#   docker build -f deploy/backend/Dockerfile -t churn-backend .
# 多阶段构建：Maven 编译打包 → 只把可执行 jar 拷进 JRE 运行时镜像
# ============================================================

# ---------- 阶段 1：构建 ----------
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /build

# 先拷 pom 预下载依赖（利用 Docker 层缓存；失败不影响后续真实构建）
COPY src/pom.xml ./pom.xml
RUN mvn -q -B -DskipTests dependency:go-offline || true

# 再拷源码打包（pom.xml 中 java.version=17，与构建/运行镜像一致）
COPY src/src ./src
RUN mvn -q -B -DskipTests package

# ---------- 阶段 2：运行 ----------
FROM eclipse-temurin:17-jre

WORKDIR /app

# curl 仅用于容器健康检查（curl -fsS http://127.0.0.1:8080/api/health）
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-XX:MaxRAMPercentage=75.0"

COPY --from=build /build/target/churn-backend-1.0.0.jar /app/app.jar

EXPOSE 8080

# 数据源 / 模型服务地址 / JWT 密钥全部由 docker-compose.yml 的环境变量注入
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
