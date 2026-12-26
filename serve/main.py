"""P2 模型服务：把 06 的随机森林模型封装成 HTTP 接口（FastAPI）。

启动（两种方式都可以，在 C:\\xm1 目录下）：
    方式一（推荐）：C:/python313/python.exe -m uvicorn serve.main:app --host 127.0.0.1 --port 8000
    方式二（直接运行）：C:/python313/python.exe serve/main.py
接口文档（自动生成）：http://127.0.0.1:8000/docs
说明：/docs 只是接口调试页，真正的可视化前端在 web\\（P4 Vue 项目），不要直接运行 predictor.py。

接口清单：
    GET  /               服务说明
    GET  /health         健康检查
    GET  /model-info     模型信息（阈值、风险等级规则、Top 字段重要性、测试集指标）
    POST /predict        单条客户预测（JSON）
    POST /predict/batch  批量预测（上传 CSV 文件，最多 5000 行）
"""
from __future__ import annotations

from collections import Counter
from contextlib import asynccontextmanager
from io import BytesIO
from pathlib import Path

import pandas as pd
from fastapi import FastAPI, File, HTTPException, UploadFile
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

try:  # 作为包导入（uvicorn serve.main:app）
    from .predictor import FEATURES, ChurnPredictor
except ImportError:  # 直接运行 python serve/main.py
    from predictor import FEATURES, ChurnPredictor

ROOT = Path(__file__).resolve().parent.parent
METRICS_PATH = ROOT / "results" / "metrics_random_forest.csv"
MODEL_NAME = "random_forest"
MODEL_CN = "随机森林"
BATCH_LIMIT = 5000

predictor: ChurnPredictor | None = None


@asynccontextmanager
async def lifespan(app: FastAPI):
    """服务启动时加载一次模型，常驻内存。"""
    global predictor
    predictor = ChurnPredictor()
    yield


app = FastAPI(
    title="电信客户流失预测 · 模型服务",
    description="基于随机森林（阈值 0.35）的客户流失概率预测与风险等级判定。"
                "本服务只提供 JSON 接口，可视化界面在 web\\（P4 Vue 前端）。",
    version="1.0.0",
    lifespan=lifespan,
    openapi_tags=[
        {"name": "系统", "description": "健康检查与模型信息"},
        {"name": "预测", "description": "单条 / 批量流失预测"},
    ],
)

# 开发阶段允许任意来源跨域（P4 前端 localhost:5173 直接调用）；上线由 Nginx 同源代理，可收紧
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


# ---------------- 请求 / 响应模型 ----------------
class CustomerIn(BaseModel):
    """单条预测输入：19 个原始特征字段（与 train.csv 列名一致）。"""
    customerID: str | None = Field(None, description="客户编号（可选，仅回显）")
    gender: str = Field(..., examples=["Female"])
    SeniorCitizen: int = Field(..., ge=0, le=1, description="是否老年人：0 否 / 1 是")
    Partner: str = Field(..., examples=["Yes"])
    Dependents: str = Field(..., examples=["No"])
    tenure: int = Field(..., ge=0, le=120, description="在网月数")
    PhoneService: str = Field(..., examples=["Yes"])
    MultipleLines: str = Field(..., examples=["No"])
    InternetService: str = Field(..., examples=["Fiber optic"])
    OnlineSecurity: str = Field(..., examples=["No"])
    OnlineBackup: str = Field(..., examples=["Yes"])
    DeviceProtection: str = Field(..., examples=["No"])
    TechSupport: str = Field(..., examples=["No"])
    StreamingTV: str = Field(..., examples=["Yes"])
    StreamingMovies: str = Field(..., examples=["No"])
    Contract: str = Field(..., examples=["Month-to-month"])
    PaperlessBilling: str = Field(..., examples=["Yes"])
    PaymentMethod: str = Field(..., examples=["Electronic check"])
    MonthlyCharges: float = Field(..., ge=0, description="月消费")
    TotalCharges: float = Field(..., ge=0, description="累计消费")

    model_config = {
        "json_schema_extra": {
            "example": {
                "customerID": "7590-VHVEG",
                "gender": "Female", "SeniorCitizen": 0, "Partner": "Yes", "Dependents": "No",
                "tenure": 1, "PhoneService": "No", "MultipleLines": "No phone service",
                "InternetService": "DSL", "OnlineSecurity": "No", "OnlineBackup": "Yes",
                "DeviceProtection": "No", "TechSupport": "No", "StreamingTV": "No",
                "StreamingMovies": "No", "Contract": "Month-to-month", "PaperlessBilling": "Yes",
                "PaymentMethod": "Electronic check", "MonthlyCharges": 29.85, "TotalCharges": 29.85,
            }
        }
    }


class RiskFactor(BaseModel):
    feature: str
    value: str | int | float
    importance: float
    reason: str


class PredictItem(BaseModel):
    customerID: str | None = None
    churn_probability: float
    predicted_churn: bool
    risk_level: str
    risk_factors: list[RiskFactor]


class PredictResponse(PredictItem):
    threshold: float
    model: str


class BatchSummary(BaseModel):
    total: int
    high_risk: int
    medium_risk: int
    low_risk: int
    predicted_churn: int
    avg_probability: float


class BatchResponse(BaseModel):
    summary: BatchSummary
    threshold: float
    model: str
    items: list[PredictItem]


# ---------------- 接口 ----------------
@app.get("/", include_in_schema=False, summary="服务说明")
def root():
    return {
        "service": "电信客户流失预测 · 模型服务（P2）",
        "note": "本服务只提供 JSON 接口；可视化前端在 web\\（P4 Vue 项目）",
        "docs": "/docs",
        "endpoints": ["/health", "/model-info", "/predict", "/predict/batch"],
    }


@app.get("/health", tags=["系统"], summary="健康检查")
def health():
    return {
        "status": "ok",
        "model": MODEL_NAME,
        "threshold": predictor.threshold,
        "n_features": len(FEATURES),
    }


@app.get("/model-info", tags=["系统"], summary="模型信息")
def model_info():
    metrics = pd.read_csv(METRICS_PATH, encoding="utf-8-sig").iloc[0].to_dict()
    metrics = {k: (round(float(v), 4) if isinstance(v, (int, float)) else str(v)) for k, v in metrics.items()}
    return {
        "model": MODEL_NAME,
        "model_name": MODEL_CN,
        "threshold": predictor.threshold,
        "high_threshold": predictor.high_threshold,
        "risk_level_rule": "流失概率 ≥ 0.60 为高风险，0.35–0.60 为中风险，< 0.35 为低风险",
        "features": FEATURES,
        "feature_importance": [
            {"feature": k, "importance": v} for k, v in list(predictor.feature_importance.items())[:10]
        ],
        "test_metrics": metrics,
    }


@app.post("/predict", response_model=PredictResponse, tags=["预测"], summary="单条客户流失预测")
def predict_one(customer: CustomerIn):
    try:
        result = predictor.predict([customer.model_dump()])[0]
    except ValueError as e:
        raise HTTPException(status_code=400, detail=str(e))
    return {**result, "threshold": predictor.threshold, "model": MODEL_NAME}


@app.post("/predict/batch", response_model=BatchResponse, tags=["预测"], summary="批量预测（上传 CSV）")
async def predict_batch(file: UploadFile = File(..., description="CSV 文件，需含 19 个特征列，可含 customerID")):
    if not (file.filename or "").lower().endswith(".csv"):
        raise HTTPException(status_code=400, detail="只支持 .csv 文件")
    content = await file.read()
    try:
        df = pd.read_csv(BytesIO(content))
    except Exception:
        raise HTTPException(status_code=400, detail="CSV 解析失败，请检查文件格式与编码")
    if len(df) == 0:
        raise HTTPException(status_code=400, detail="CSV 没有数据行")
    if len(df) > BATCH_LIMIT:
        raise HTTPException(status_code=400, detail=f"单次最多 {BATCH_LIMIT} 行，当前 {len(df)} 行")
    missing = [c for c in FEATURES if c not in df.columns]
    if missing:
        raise HTTPException(status_code=400, detail=f"CSV 缺少字段：{missing}")
    try:
        items = predictor.predict(df.to_dict(orient="records"))
    except ValueError as e:
        raise HTTPException(status_code=400, detail=str(e))

    levels = Counter(i["risk_level"] for i in items)
    summary = {
        "total": len(items),
        "high_risk": levels.get("高风险", 0),
        "medium_risk": levels.get("中风险", 0),
        "low_risk": levels.get("低风险", 0),
        "predicted_churn": sum(1 for i in items if i["predicted_churn"]),
        "avg_probability": round(sum(i["churn_probability"] for i in items) / len(items), 4),
    }
    return {"summary": summary, "threshold": predictor.threshold, "model": MODEL_NAME, "items": items}


if __name__ == "__main__":
    # 直接运行 python serve/main.py 时的入口（与 uvicorn 命令等价）
    import uvicorn

    uvicorn.run(app, host="127.0.0.1", port=8000)
