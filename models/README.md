# 模型文件说明

## 1. 文件清单

| 文件 | 大小 | 模型 | 测试集 ROC-AUC | 测试集 F1（阈值 0.5） |
|---|---:|---|---:|---:|
| `decision_tree.joblib` | 约 12 KB | 决策树（`criterion=entropy, max_depth=5, min_samples_leaf=10, class_weight=balanced`） | 0.8369 | 0.6174 |
| `random_forest.joblib` | 约 8.8 MB | 随机森林（`n_estimators=400, max_depth=8, min_samples_leaf=5, class_weight=balanced`） | **0.8421** | **0.6294** |
| `svm_rbf.joblib` | 约 1.1 MB | SVM-RBF（`C=1, gamma=0.01, class_weight=balanced`）+ `CalibratedClassifierCV(cv=5)` | 0.8338 | 0.6150 |

- 三个模型共约 **10 MB**（其中随机森林 400 棵树占 90%），仓库完全可以承载，因此保留 joblib 产物，方便直接启动 `serve/` 服务演示。
- 性能最好的是 `random_forest.joblib`，模型服务与前端默认使用它；`serve/predictor.py` 顶部的决策阈值（0.35）与高风险阈值（0.60）即作用在该模型上。

## 2. 产物格式

三个文件都是 `joblib` 保存的 **scikit-learn `Pipeline`**（`sklearn 1.9.1` / `joblib 1.6.0` 训练并导出）：

```
Pipeline(steps=[
  ('prep', ColumnTransformer(
      'num' -> StandardScaler()      4 个数值列：tenure, MonthlyCharges, TotalCharges, SeniorCitizen
      'cat' -> OneHotEncoder(handle_unknown='ignore', sparse_output=False)  15 个类别列
  )),                                   # 独热后共 45 维特征
  ('clf', 分类器)
])
```

- 输入为 **19 个原始字段**（不含 `customerID` 与 `Churn`），列顺序与 `data/train.csv` 一致即可，预处理已封装在 Pipeline 内，调用方无需再编码。
- 训练只使用 `data/train.csv`（5,634 行）；`data/test.csv`（1,409 行）仅作最终评估与系统演示。
- 二进制内只包含 sklearn 对象，不内嵌本机路径、数据或任何个人信息。

## 3. 加载示例

```python
import joblib
import pandas as pd

model = joblib.load("models/random_forest.joblib")
FEATURES = [
    "gender", "SeniorCitizen", "Partner", "Dependents", "tenure",
    "PhoneService", "MultipleLines", "InternetService", "OnlineSecurity",
    "OnlineBackup", "DeviceProtection", "TechSupport", "StreamingTV",
    "StreamingMovies", "Contract", "PaperlessBilling", "PaymentMethod",
    "MonthlyCharges", "TotalCharges",
]
df = pd.read_csv("data/test.csv").head(5)
proba = model.predict_proba(df[FEATURES])[:, 1]   # 流失概率
```

服务端用法见 `serve/predictor.py`（含字段校验、风险等级与风险因素规则）。

## 4. 重新训练 / 精简仓库

- 依次运行 `notebooks/05_决策树训练.ipynb`、`06_随机森林训练.ipynb`、`07_SVM训练.ipynb` 会重新生成这三个文件（`random_state=42`，环境需与 `requirements.txt` 中的 scikit-learn 版本一致，否则可能有版本告警）。
- 如果更希望仓库只保留代码与分析结果，也可以删除本目录的 `*.joblib` 后重新训练；`serve/` 启动前需要先运行 05–07 生成模型（`deploy/predict/Dockerfile` 构建镜像时同样依赖这三个文件）。
