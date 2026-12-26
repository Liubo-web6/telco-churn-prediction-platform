# 电信客户流失预测平台

> 从 7,043 条电信客户数据出发，完成 **数据清洗 → EDA → 特征工程 → 三模型对比 → 成本敏感阈值 → 防泄漏实验**，再把模型封装成 **FastAPI 服务 + MySQL + Spring Boot 后端 + Vue 3 前端** 的可演示系统。

**项目亮点**

- **三种模型对比**：决策树、随机森林、SVM-RBF 统一用 `Pipeline` 封装预处理（只在训练折内拟合），按 8:2 分层划分，5 折分层交叉验证 + 网格搜索调参。
- **随机森林效果最好**：测试集 ROC-AUC **0.8421**、PR-AUC **0.6519**、F1 **0.6294**。
- **成本敏感阈值**：在折外预测（OOF）上按「漏判代价 5 : 误报代价 1」选定阈值 **0.35**，召回率从 0.797 提升到 **0.882**，374 名流失客户漏判从 76 降到 **44**。
- **防泄漏对照实验**：量化「先过采样再交叉验证」会把 CV F1 从 0.6335 虚高到 0.8029（+0.169）。
- **完整系统**：MySQL 4 张表、12 个业务接口、4 个模型服务接口、5 个前端页面；每次预测追加落库，按「每客户取最新一条」生成风险名单。

**核心结果**

| 模型评估：三模型 ROC 曲线（测试集 1,409 人） | 系统界面：首页看板（FastAPI + MySQL + Spring Boot + Vue 3） |
|---|---|
| ![三模型 ROC 曲线](docs/figures/图6_ROC曲线.png) | ![首页看板](docs/screenshots/dashboard.png) |

> 更多图表：[PR 曲线](docs/figures/图7_PR曲线.png)、[阈值分析](docs/figures/图10_阈值分析.png)；更多界面：[风险名单](docs/screenshots/risk.png)、[单条预测](docs/screenshots/predict.png)、[模型信息](docs/screenshots/model.png)。

## 快速导航

| 想看什么 | 去哪里 |
|---|---|
| 原始数据 / 清洗后数据 / 训练测试划分（来源、许可、字段说明见 [`data/README.md`](data/README.md)） | `data/` |
| 11 个 notebook（按 01 → 11 顺序运行） | `notebooks/` |
| 论文图表 图 1–图 11 | `docs/figures/` |
| 系统架构图、E-R 图、界面截图 | `docs/screenshots/` |
| 结果 CSV（三模型指标、逐样本预测、学习曲线、特征重要性、阈值/误差分析、Top20 名单） | `results/` |
| 训练好的 3 个模型（joblib Pipeline，格式与重新训练说明见 [`models/README.md`](models/README.md)） | `models/` |
| FastAPI 模型服务（2 个文件） | `serve/` |
| MySQL 建库建表与种子数据 SQL | `sql/` |
| Spring Boot 业务后端（Maven 工程） | `src/` |
| Vue 3 前端（5 个页面） | `web/` |
| 部署配置（Docker Compose / Nginx，可选） | `deploy/`、`docker-compose*.yml` |
| 开发过程记录（详细版） | `docs/开发记录.md`、`docs/实验记录.md`、`docs/实验记录2.md` |

## 模块分工

| 目录 | 技术 | 负责什么 |
|---|---|---|
| `notebooks/` | Jupyter + pandas / scikit-learn | **数据分析与建模**：数据加载与质量核查、清洗与 EDA、特征工程、三模型训练调参、阈值分析、防泄漏对照，共 11 个 notebook |
| `serve/` | FastAPI + joblib | **模型推理服务**：常驻加载 `models/random_forest.joblib` Pipeline，提供 `/health`、`/model-info`、`/predict`、`/predict/batch` 4 个推理接口；不连数据库，不做业务鉴权 |
| `src/` | Spring Boot 3 + MyBatis-Plus | **业务后端**：JWT 登录鉴权、客户/预测/看板/模型信息 12 个 REST 接口；负责 MySQL 读写并调用 `serve/` 推理（含超时与 503 降级），自身不训练模型、不直接加载 joblib |
| `web/` | Vue 3 + Vite | **前端展示**：登录、首页看板、风险名单、流失预测、模型信息 5 个页面 |
| `sql/` | MySQL 8 | 4 张表的建表脚本与演示种子数据 |

一句话数据流：`web` → `src`（鉴权 + 业务 + 落库）→ `serve`（加载 `models/` 推理）→ 返回流失概率、风险等级与风险因素，由 `src` 写入 `prediction_record` 并在看板、风险名单展示。

## 系统架构

![系统总体架构](docs/screenshots/architecture.png)

- **展示层**：Vue 3 单页应用，登录、首页看板、风险名单、流失预测、模型信息 5 个页面；axios 拦截器自动带 token，401 跳回登录页。
- **业务后端**：Spring Boot 3 + MyBatis-Plus，JWT（HS512，12 小时）登录鉴权与拦截器；通过 `RestClient` 调用模型服务，并做超时与 503 降级。
- **模型服务**：FastAPI 常驻加载 `random_forest.joblib`（预处理 + 随机森林一体 Pipeline），返回流失概率、风险等级与风险因素。
- **数据库**：MySQL 8，4 张表（`sys_user`、`customer`、`prediction_record`、`model_metric`），utf8mb4 / InnoDB，含主键、唯一键与 4 个二级索引。

## 数据与建模

- **数据集**：Telco Customer Churn（IBM 公开样例数据，Kaggle [`blastchar/telco-customer-churn`](https://www.kaggle.com/datasets/blastchar/telco-customer-churn)；来源、许可与字段说明见 [`data/README.md`](data/README.md)），7,043 行 × 21 列，流失率 26.54%。
- **预处理**：修复 11 条 `TotalCharges` 空白串 → 分层 8:2 划分（训练 5,634 / 测试 1,409）→ `ColumnTransformer` 数值标准化 + 类别独热编码，全部封装进 `Pipeline`。
- **特征**：19 个入模字段；随机森林默认阈值下特征重要性前五为 月付合同（0.160）、在网时长（0.118）、总消费（0.085）、两年合同（0.079）、无在线安全服务（0.071）。
- **模型对比**（测试集，阈值 0.5）：

| 模型 | Accuracy | Precision | Recall | F1 | ROC-AUC | PR-AUC | 5 折 CV ROC-AUC |
|---|---:|---:|---:|---:|---:|---:|---:|
| 决策树 | 0.7537 | 0.5253 | 0.7487 | 0.6174 | 0.8369 | 0.6246 | 0.8323 ± 0.0091 |
| **随机森林** | 0.7509 | 0.5201 | **0.7968** | **0.6294** | **0.8421** | **0.6519** | **0.8481 ± 0.0096** |
| SVM-RBF | **0.7956** | **0.6150** | 0.6150 | 0.6150 | 0.8338 | 0.6304 | 0.8424 ± 0.0101 |

- **阈值选择**（随机森林，测试集 374 名流失客户）：

| 阈值 | 预测流失人数 | 召回率 | 漏判 | 误报 | F1 |
|---|---:|---:|---:|---:|---:|
| 0.50（默认） | 573 | 0.7968 | 76 | 275 | 0.6294 |
| **0.35（采用）** | 739 | **0.8824** | **44** | 409 | 0.5930 |

- **防泄漏对照**（5 折 CV）：

| 做法 | CV ROC-AUC | CV F1 | 相对基线 |
|---|---:|---:|---:|
| ① Pipeline 折内 fit（基线） | 0.8472 | 0.6335 | — |
| ② 预处理全量 fit（轻度泄漏） | 0.8472 | 0.6332 | 0.0000 / −0.0004 |
| ③ 先过采样再 CV（重度泄漏） | 0.8777 | 0.8029 | +0.0305 / **+0.1694** |
| ④ 折内过采样（正确做法） | 0.8445 | 0.6324 | −0.0027 / −0.0011 |

## 系统实现

**数据库表（4 张，共 56 个字段）**

| 表 | 字段数 | 说明 |
|---|---:|---|
| `sys_user` | 8 | 系统用户，密码存 BCrypt 密文 |
| `customer` | 22 | 测试集 1,409 位客户（含 `actual_churn` 仅作复盘） |
| `prediction_record` | 12 | 每次预测追加一行；`risk_factors` 存 JSON 风险因素；`batch_id` 区分批次 |
| `model_metric` | 14 | 三模型测试集指标，`is_best` 标记最优模型 |

![数据库 E-R 图](docs/screenshots/er.png)

风险名单与看板使用「每个客户取最新一条预测」的相关子查询：

```sql
SELECT p.risk_level, COUNT(*) AS cnt
FROM prediction_record p
WHERE p.id = (SELECT MAX(q.id) FROM prediction_record q WHERE q.customerID = p.customerID)
GROUP BY p.risk_level;
```

**接口清单**

- 模型服务（FastAPI，端口 8000）：`GET /health`、`GET /model-info`、`POST /predict`（单条 JSON）、`POST /predict/batch`（CSV 上传，≤5,000 行）。
- 业务后端（Spring Boot，端口 8080，除登录与 `/api/health` 外均需 `Authorization: Bearer <token>`）：

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/health` | 健康检查（含客户数） |
| POST | `/api/auth/login` | 登录，返回 JWT（HS512，12h） |
| GET | `/api/auth/me` | 当前登录用户 |
| GET | `/api/customers` | 客户分页 + 客户编号搜索 |
| GET | `/api/customers/{id}` | 客户详情 |
| POST | `/api/predict/single` | 单条预测并落库 |
| POST | `/api/predict/batch` | 批量预测（事务落库、UUID 批次号） |
| GET | `/api/predictions` | 预测历史（按客户 / 批次筛选） |
| GET | `/api/predictions/latest` | 每客户最新预测（风险名单，服务端分页） |
| GET | `/api/dashboard/overview` | 看板：指标卡、风险分布、三模型对比、特征重要性、阈值–代价曲线 |
| GET | `/api/dashboard/summary` | 汇总数字（客户数、风险分布、预测流失、平均概率、最优模型） |
| GET | `/api/dashboard/trend` | 按天统计预测次数 |

**界面截图**：看板（见「核心结果」）、[单条预测](docs/screenshots/predict.png)、[批量预测](docs/screenshots/predict-batch.png)、[风险名单](docs/screenshots/risk.png)、[模型信息](docs/screenshots/model.png)、[登录页](docs/screenshots/login.png)。

![单条预测](docs/screenshots/predict.png)

## 技术栈

Python 3.13 · pandas · NumPy · scikit-learn · matplotlib · joblib · FastAPI · Uvicorn ｜ MySQL 8 · Spring Boot 3.5 · MyBatis-Plus 3.5 · JJWT · Maven ｜ Vue 3.5 · Vite 6 · Vue Router · Element Plus · ECharts · axios

## 快速开始

**环境**：Python 3.10+（开发用 3.13）、MySQL 8、JDK 17+、Node.js 18+。以下命令均在仓库根目录执行。

**1. 复现数据分析（P1）**

```bash
pip install -r requirements.txt
jupyter lab notebooks/
```

按 `01` → `11` 顺序 Run All。notebook 内路径均为仓库相对路径，输出会写回 `data/`、`models/`、`results/`、`docs/figures/`。仓库中的 notebook 已清空输出以保持轻量，所有结果文件已随仓库提供。

**2. 初始化数据库**

```bash
mysql -uroot -p < sql/01_schema.sql        # 建库 churn_db + 4 张表
mysql -uroot -p < sql/02_seed_user.sql     # 演示账号
mysql -uroot -p < sql/03_seed_customer.sql # 1,409 位客户
mysql -uroot -p < sql/04_seed_metrics.sql  # 三模型指标
```

**3. 启动模型服务（端口 8000）**

```bash
pip install -r serve/requirements.txt
python serve/main.py
# 接口文档：http://127.0.0.1:8000/docs
```

**4. 启动业务后端（端口 8080）**

```bash
cd src
./mvnw spring-boot:run          # Windows 用 mvnw.cmd spring-boot:run
# 或打包后运行：./mvnw -DskipTests package && java -jar target/churn-backend-1.0.0.jar
```

默认连接 `127.0.0.1:3306` 的 `churn_db`（`root/root`），可用环境变量 `SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD`、`APP_JWT_SECRET` 覆盖。

**5. 启动前端（端口 5173）**

```bash
cd web
npm install
npm run dev
```

浏览器打开 <http://localhost:5173>，演示账号 **admin / 123456**。

**Windows 一键脚本**：后端已打包、前端已 `npm install` 后，双击 `一键启动.bat` 会依次拉起三个服务并打开浏览器；`一键停止.bat` 结束占用 8000 / 8080 / 5173 的进程。

## 目录结构

```
├── data/                 原始数据、清洗后数据、train/test 划分（来源、许可、字段见 data/README.md）
├── notebooks/            11 个 notebook（01 数据概览 → 11 防泄漏对照）
├── models/               decision_tree / random_forest / svm_rbf（joblib Pipeline，说明见 models/README.md）
├── results/              12 个结果 CSV
├── docs/
│   ├── figures/          图 1–图 11（matplotlib 输出，200 dpi）
│   ├── screenshots/      架构图、E-R 图、6 张系统截图
│   └── 开发记录.md、实验记录.md、实验记录2.md
├── serve/                FastAPI 模型服务（main.py、predictor.py）
├── sql/                  01_schema / 02_seed_user / 03_seed_customer / 04_seed_metrics
├── src/                  Spring Boot 3 业务后端（controller/service/mapper/entity/dto/security/config）
├── web/                  Vue 3 + Vite 前端（views: Login / Dashboard / RiskList / Predict / ModelInfo）
├── deploy/               Docker / Nginx 配置（可选）
├── 一键启动.bat / 一键停止.bat
└── requirements.txt      数据分析依赖
```

## 说明

- 数据集为 IBM 公开的 Telco Customer Churn 样例数据（Kaggle `blastchar/telco-customer-churn`），不含姓名、手机号、邮箱、住址等个人信息，仅用于学习与课程作品；来源与许可见 [`data/README.md`](data/README.md)。
- 模型服务阈值（0.35 / 高风险 0.60）与风险因素规则位于 `serve/predictor.py` 顶部，修改后后端与前端会自动跟随。
- `docs/` 下的实验记录为开发过程原文，已去除个人姓名与本机用户目录，仅保留方法与结果记录。
