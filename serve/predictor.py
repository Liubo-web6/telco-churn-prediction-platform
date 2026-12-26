"""模型服务核心：加载 06 保存的随机森林 Pipeline，做单条 / 批量预测与风险解释。

约定（与 04–10 完全一致）：
- 输入 19 个原始字段（不含 customerID、Churn），列名与训练数据一致；
- 模型 = Pipeline(ColumnTransformer, RandomForest)，预处理已封装在管道内，直接喂原始字段即可；
- 判定阈值 0.35（10 在 OOF 上按 5×FN+1×FP 代价选出的推荐阈值），
  风险等级：≥0.60 高风险，≥0.35 中风险，<0.35 低风险。
"""
from __future__ import annotations

from pathlib import Path

import joblib
import pandas as pd

ROOT = Path(__file__).resolve().parent.parent
MODEL_PATH = ROOT / "models" / "random_forest.joblib"
IMPORTANCE_PATH = ROOT / "results" / "feature_importance_encoded.csv"

# 与 04–07 完全一致的字段定义
NUM_COLS = ["tenure", "MonthlyCharges", "TotalCharges", "SeniorCitizen"]
CAT_COLS = [
    "gender", "Partner", "Dependents", "PhoneService", "MultipleLines",
    "InternetService", "OnlineSecurity", "OnlineBackup", "DeviceProtection",
    "TechSupport", "StreamingTV", "StreamingMovies", "Contract",
    "PaperlessBilling", "PaymentMethod",
]
FEATURES = NUM_COLS + CAT_COLS  # 19 个输入字段，顺序固定

# 业务阈值（来源：10 阈值分析，OOF 上代价最低）
THRESHOLD = 0.35
HIGH_THRESHOLD = 0.60

# 风险因素规则：来自 03 EDA 表 8 的关键类别流失率，命中即作为该客户的"主要风险因素"
RISK_RULES = {
    "Contract": {"Month-to-month": "月付合同流失率 42.71%，远高于两年合同的 2.83%"},
    "InternetService": {"Fiber optic": "光纤用户流失率 41.89%，DSL 为 18.96%"},
    "PaymentMethod": {"Electronic check": "电子支票用户流失率 45.29%"},
    "TechSupport": {"No": "无技术支持用户流失率 41.64%"},
}


class ChurnPredictor:
    """随机森林流失预测器：模型 + 阈值 + 特征重要性 + 规则解释。"""

    def __init__(self, model_path: Path = MODEL_PATH):
        if not model_path.exists():
            raise FileNotFoundError(f"找不到模型文件：{model_path}，请先运行 06_随机森林训练.ipynb")
        self.model = joblib.load(model_path)
        self.threshold = THRESHOLD
        self.high_threshold = HIGH_THRESHOLD
        self.feature_importance = self._load_importance()

    @staticmethod
    def _load_importance() -> dict[str, float]:
        """把 09 的编码特征不纯度重要性按「原始字段」汇总，用于风险因素排序。"""
        df = pd.read_csv(IMPORTANCE_PATH, encoding="utf-8-sig")
        agg = df.groupby("原始字段")["不纯度重要性"].sum().sort_values(ascending=False)
        return {k: round(float(v), 4) for k, v in agg.items()}

    @staticmethod
    def _to_frame(records: list[dict]) -> pd.DataFrame:
        """把记录列表转成模型输入 DataFrame：校验字段、转数值类型、检查缺失。"""
        df = pd.DataFrame(records)
        missing = [c for c in FEATURES if c not in df.columns]
        if missing:
            raise ValueError(f"缺少字段：{missing}")
        df = df[FEATURES].copy()
        for c in NUM_COLS:
            df[c] = pd.to_numeric(df[c], errors="coerce")
        bad = df.isna().any()
        if bad.any():
            raise ValueError(f"字段存在缺失或无法转成数值：{bad[bad].index.tolist()}")
        return df

    def risk_level(self, proba: float) -> str:
        if proba >= self.high_threshold:
            return "高风险"
        if proba >= self.threshold:
            return "中风险"
        return "低风险"

    def risk_factors(self, record: dict) -> list[dict]:
        """返回该客户命中的高风险特征（最多 5 条，按字段重要性降序）。"""
        factors: list[dict] = []
        for feat, rules in RISK_RULES.items():
            value = record.get(feat)
            if value in rules:
                factors.append({
                    "feature": feat,
                    "value": value,
                    "importance": self.feature_importance.get(feat, 0.0),
                    "reason": rules[value],
                })
        try:
            if float(record.get("tenure", 999)) <= 12:
                factors.append({
                    "feature": "tenure",
                    "value": record.get("tenure"),
                    "importance": self.feature_importance.get("tenure", 0.0),
                    "reason": "在网 12 个月内的新客户流失率明显偏高",
                })
        except (TypeError, ValueError):
            pass
        factors.sort(key=lambda x: -x["importance"])
        return factors[:5]

    def predict(self, records: list[dict]) -> list[dict]:
        """批量预测：返回每条记录的概率、是否流失、风险等级、主要风险因素。"""
        if not records:
            return []
        df = self._to_frame(records)
        proba = self.model.predict_proba(df)[:, 1]
        results = []
        for rec, p in zip(records, proba):
            p = float(p)
            results.append({
                "customerID": rec.get("customerID"),
                "churn_probability": round(p, 4),
                "predicted_churn": bool(p >= self.threshold),
                "risk_level": self.risk_level(p),
                "risk_factors": self.risk_factors(rec),
            })
        return results
