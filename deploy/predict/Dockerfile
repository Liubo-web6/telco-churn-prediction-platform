# ============================================================
# P2 模型服务镜像（FastAPI + 随机森林）
# 构建上下文：仓库根目录（docker compose 自动使用项目根目录）
#   docker build -f deploy/predict/Dockerfile -t churn-predict .
# 只 COPY 推理必需的 3 份内容：serve/、models/、results/ 中两个 CSV
# ============================================================
# 与本地训练/保存模型用的 Python 3.13 保持一致，避免 pandas / sklearn 版本差异影响 joblib 反序列化
FROM python:3.13-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    TZ=Asia/Shanghai

WORKDIR /app

# 先装依赖（单独一层，requirements.txt 不变时可复用缓存）
COPY serve/requirements.txt /app/serve/requirements.txt
RUN pip install --no-cache-dir -r /app/serve/requirements.txt

# 再拷代码与模型文件（目录结构与本地一致：predictor.py 用 ROOT = serve 的上一级来找 models/ 与 results/）
COPY serve/ /app/serve/
COPY models/ /app/models/
COPY results/feature_importance_encoded.csv /app/results/feature_importance_encoded.csv
COPY results/metrics_random_forest.csv /app/results/metrics_random_forest.csv

EXPOSE 8000

# 监听 0.0.0.0 才能被同一 Docker 网络内的后端容器访问（本地直接运行 serve/main.py 时仍是 127.0.0.1）
CMD ["uvicorn", "serve.main:app", "--host", "0.0.0.0", "--port", "8000"]
