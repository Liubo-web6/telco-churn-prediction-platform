# 电信客户流失预测平台（课程作品 → AI 全栈简历项目）

> 主目录：`C:\xm1`。所有项目文件都放在这里。
> 当前阶段：**P1 数据分析与建模 ✅ → P2 模型服务 ✅ → P3 业务后端 ✅（P3-1 ~ P3-6）→ P4 前端 ✅（已接真实后端）→ P5 部署 ✅（Docker Compose + Nginx + HTTPS 配置就绪，本机等价链路已实测）**；

## 一、项目定位

| 项 | 内容 |
| 任务 | 二分类：预测客户是否流失（`Churn` = Yes / No），并解释流失驱动因素 |
| 数据集 | 和鲸社区「Telco Customer Churn 电信用户流失数据集」，7043 行 × 21 列 |
| 三种算法 | 决策树、随机森林、SVM（RBF 核） |
| 主指标 | ROC-AUC、F1（正类 = 流失），辅以 Accuracy / Precision / Recall |
| 后续目标 | 升级为 SpringBoot + Vue 的客户流失预警平台，作为 AI 全栈简历项目 |

## 二、目录结构

```
C:\xm1
├── README.md                      本文件：大纲、步骤、核查记录、参考资源
├── .vscode\settings.json          VSCode 解释器与编码配置（python313，UTF-8）
├── data\
│   ├── Telco-Customer-Churn.csv   原始数据（只读，不要改动）
│   ├── telco_cleaned.csv          03 清洗后的数据
│   └── train.csv / test.csv       04 划分后的建模数据（8:2 分层）
├── docs\
│   ├── 实验记录.md                字段字典、每节结论、论文用表（P1 数据分析部分）
│   ├── 实验记录2.md               工程化部分记录（P2 模型服务起：FastAPI、前端、数据库、后端、联调、部署）
│   └── figures\                   图 1–图 11（200 dpi PNG，论文可直接用）
├── models\                        05–07 保存的最佳模型（joblib）
├── results\                       各 notebook 输出的 CSV：测试集预测、指标、学习曲线、特征重要性、阈值/误差对照
├── serve\                         P2 模型服务（FastAPI）：main.py 接口、predictor.py 预测核心、requirements.txt
├── src\                           P3 业务后端（SpringBoot 3 + MyBatis-Plus + MySQL + JWT，Maven 工程）
├── sql\                           P3-1 数据库初始化脚本：01_schema / 02_seed_user / 03_seed_customer / 04_seed_metrics
├── web\                           P4 前端（Vue3 + Vite + Element Plus + ECharts）：登录、看板、风险名单、流失预测、模型信息
├── deploy\                        P5 部署：predict / backend / web 三个 Dockerfile + nginx 站点配置（HTTP / HTTPS / 本地预览）
├── docker-compose.yml             P5 一键部署（HTTP，四个容器：mysql / predict / backend / web）
├── docker-compose.https.yml       P5 一键部署（HTTPS 版，80 自动跳 443，挂载证书）
├── .env.example                   部署环境变量模板（复制为 .env 可改 MySQL 密码 / JWT 密钥 / 端口）
├── .dockerignore                  Docker 构建上下文排除清单
├── .tools\                        本地工具（Maven 3.9.16、nginx 1.30.9 for Windows；仅本机用，打包时不需要）
├── notebooks\
│   ├── 01_数据加载与概览.ipynb
│   ├── 02_数据质量核查.ipynb
│   ├── 03_数据清洗与EDA.ipynb
│   ├── 04_特征工程.ipynb
│   ├── 05_决策树训练.ipynb
│   ├── 06_随机森林训练.ipynb
│   ├── 07_SVM训练.ipynb
│   ├── 08_模型对比与评估图.ipynb
│   ├── 09_学习曲线与特征重要性.ipynb
│   ├── 10_阈值分析与误差分析.ipynb
│   └── 11_防泄漏对照实验.ipynb
└── （后续新建）论文\               课程论文
```

> 注：notebook 内的路径均为仓库相对路径（`ROOT = Path.cwd().parent if Path.cwd().name == "notebooks" else Path.cwd()`），clone 到任意目录后按 01 → 11 顺序 Run All 即可复现；运行输出（表和图）已清空以保持仓库轻量，结果见 `results\` 与 `docs\figures\`。
> 运行 notebook 时 joblib 并行临时目录统一放在项目内 `.cache\joblib\`（避开中文用户名路径导致的 UnicodeEncodeError），可随时删除、下次运行自动重建。

## 三、数据集核查记录（2026-12-19）

| 检查项 | 结果 |
|---|---|
| 文件大小 | 970,457 字节，与 IBM 官方仓库 `IBM-Labs/telco-customer-churn-on-icp4d` 中同名文件的 `size` 完全一致 |
| SHA-256 | `16320c9c1ec72448db59aa0a26a0b95401046bef5d02fd3aeb906448e3055e91` |
| 行 × 列 | 7043 行数据 + 1 行表头，21 列；无缺列/多列行 |
| 标签分布 | Churn=No 5174（73.46%），Churn=Yes 1869（26.54%） |
| 缺失 | `TotalCharges` 有 11 条空串（读取后为 object 列，需 `pd.to_numeric(errors="coerce")`） |
| 重复 | 完全重复行 0，重复 customerID 0 |
| 首/尾行 | `7590-VHVEG` … `3186-AJIEK`（与和鲸页面预览一致） |
| 字段（21） | customerID, gender, SeniorCitizen, Partner, Dependents, tenure, PhoneService, MultipleLines, InternetService, OnlineSecurity, OnlineBackup, DeviceProtection, TechSupport, StreamingTV, StreamingMovies, Contract, PaperlessBilling, PaymentMethod, MonthlyCharges, TotalCharges, Churn |

结论：文件是正版原始数据，未截断、未改列名，可放心用于后续全部实验。

## 四、总步骤（先数据模型，最后前端）

| 阶段 | 内容 | 产出 | 验收 |
|---|---|---|---|
| P0 数据 | 下载并校验数据（已完成） | `data/Telco-Customer-Churn.csv` | 7043×21，标签分布正确 |
| P1-1 | 数据加载与概览 | `notebooks/01_数据加载与概览.ipynb` | 字段画像（表 1）、数值统计（表 2） |
| P1-2 | 数据质量核查 | `notebooks/02_数据质量核查.ipynb` | 质检汇总（表 3）、空串明细（表 4）、标签分布（表 5） |
| P1-3 | 清洗 + EDA 图表 | `notebooks/03_数据清洗与EDA.ipynb` | 缺失/重复/异常处理；分布图、箱线图、相关性热力图 |
| P1-4 | 特征工程 + 防泄漏 Pipeline | `notebooks/04_特征工程.ipynb` | 分层 8:2；训练集 fit / 测试集 transform；编码列对齐 |
| P1-5 | 模型一：决策树训练与调参 | `notebooks/05_决策树训练.ipynb` | 5 折分层 CV + 网格搜索；表 13–15、`models/decision_tree.joblib` |
| P1-6 | 模型二：随机森林训练与调参 | `notebooks/06_随机森林训练.ipynb` | 5 折分层 CV + 网格搜索；表 16–18、`models/random_forest.joblib` |
| P1-7 | 模型三：SVM-RBF 训练与调参 | `notebooks/07_SVM训练.ipynb` | 5 折分层 CV + 网格搜索；表 19–21、`models/svm_rbf.joblib` |
| P1-8 | 模型对比与评估图 | `notebooks/08_模型对比与评估图.ipynb` | 表 22 三模型对比；图 5 混淆矩阵、图 6 ROC、图 7 PR |
| P1-9 | 学习曲线与特征重要性 | `notebooks/09_学习曲线与特征重要性.ipynb` | 图 8 学习曲线、图 9 特征重要性；表 23–25 |
| P1-10 | 阈值分析与误差分析 | `notebooks/10_阈值分析与误差分析.ipynb` | 图 10 阈值-指标/代价曲线；表 26–29；Top 20 风险名单、漏判/误报画像 |
| P1-11 | 防泄漏对照实验 | `notebooks/11_防泄漏对照实验.ipynb` | 表 30 四种做法对照、图 11；`results/leakage_comparison.csv`（加分点） |
| P1-12 | 论文 + 打包 | 论文 PDF、ipynb、压缩包 | 按试卷要求命名提交（放到最后做） |
| P2 模型服务 ✅ | FastAPI：`/health`、`/model-info`、`/predict`、`/predict/batch` | `serve\main.py`、`predictor.py`、`requirements.txt` | 已验证：单条/批量预测返回概率、风险等级、主要风险因素；批量结果与 06/10 一致 |
| P3-1 数据库 ✅ | MySQL 建库 `churn_db`：sys_user / customer / prediction_record / model_metric + 种子数据 | `sql\01_schema.sql` ~ `04_seed_metrics.sql` | customer 1409、admin 1、model_metric 3，已验证 |
| P3-2 工程骨架 ✅ | SpringBoot 3.5.16 + MyBatis-Plus 3.5.19 + Maven Wrapper，`GET /api/health`（含数据库连通检查） | `src\` | 返回 `database=ok、customers=1409`；CORS 已配置 |
| P3-3 登录认证 ✅ | `POST /api/auth/login` 校验 BCrypt + 签发 JWT、`GET /api/auth/me`、JWT 拦截器 | `src\...\security\JwtUtil`、`JwtInterceptor`、`AuthController` 等 | 错误密码/无 token/篡改/过期均 401，正确 token 返回 admin 信息；已验证 |
| P3-4 预测接口 ✅ | 客户分页/搜索/详情 + 单条/批量预测（调 P2 FastAPI，结果写入 `prediction_record`）+ 预测记录查询 | `CustomerController`、`PredictController`、`PredictClient`、`PredictService` | 单条 0.9275 一致；批量全部 1409 → 449/290/670、0.9s；1413 条落库已核对 |
| P3-5 看板统计 ✅ | 风险分布、预测趋势、三模型指标、特征重要性、阈值曲线、防泄漏、学习曲线 | `DashboardController`、`DashboardService`、`data\insights.json` | 风险 449/290/670、预测流失 739、平均概率 0.4083；重复预测不重复计数 |
| P3-6 前端接后端 ✅ | 登录换真实 JWT，看板/名单/预测/模型信息全部走 SpringBoot；新增 `GET /api/predictions/latest` | `web\src\api\index.js`、5 个页面、`PredictController` 等 | 端到端实测：登录→看板 4 图→名单首行 0295-PPHDO 92.8%→单条 0.9275→批量 449/290/670→模型信息，控制台 0 报错 |
| P4 前端 ✅ | Vue3 + Vite + Element Plus + ECharts | `web\` | 登录页、首页看板、风险名单、流失预测（单条选客户 + 全部批量）、模型信息；已与 P3 真实后端联调 |
| P5 部署 | Docker Compose + Nginx + HTTPS | `deploy\` | 线上可访问，简历写地址 |

> 约定：notebook 只放「能运行的代码 + 输出表/图」，一格一个完整模块；字段解释、结论、论文表格统一写到 `docs/实验记录.md`。

## 五、参考资源（GitHub）

| 仓库 | 用途 | 备注 |
|---|---|---|
| `IBM-Labs/telco-customer-churn-on-icp4d` | 数据原始出处 | 本次数据与该仓库文件大小一致 |
| `Pegah-Ardehkhani/Customer-Churn-Prediction-and-Analysis` | P1 评估 / 调参 / 特征重要性参考 | 15 star，Plotly + GridSearchCV |
| `Shubha23/Exploratory-Data-Analysis-Telco-Customer-Churn-Prediction` | 算法覆盖 KMeans / MLP / SVM-RBF / RF | 15 star，对照论文理论章节 |
| `cloudera/CML_AMP_Churn_Prediction` | 可解释性（LIME）参考 | 18 star |
| `thea1024/telecom-churn-prediction` | P2 形态参考：Flask + 五模型 + SHAP + 批量筛查 | 2026-12 更新；README 自述为教学演示项目 |
| `shiyecoder/a-023-flask-customer-churn-prediction` | 仅作 UI 参考（Flask + Vue 界面截图） | 无源码，不用于抄代码 |
| `wwqking/graduation-project-530-` | 不推荐 | 标题写 SpringBoot+Vue，实为引流模板，截图 404 |

> 注：GitHub 按 "churn prediction springboot" 搜到的开源仓库为 0，SpringBoot 版的客户流失开源项目很少，做完本身有区分度。

## 六、模型服务（P2，已完成）

```bash
cd C:\xm1
C:/python313/python.exe -m pip install -r serve/requirements.txt          # 首次安装依赖（已装过可跳过）
C:/python313/python.exe -m uvicorn serve.main:app --host 127.0.0.1 --port 8000
```

- 接口文档（自动生成，可直接在浏览器点 Try it out 测试）：http://127.0.0.1:8000/docs
- 接口清单：
  - `GET /health`：健康检查，返回模型名、阈值、特征数
  - `GET /model-info`：阈值与风险等级规则、Top 10 字段重要性、测试集指标
  - `POST /predict`：单条预测（JSON，19 个特征字段 + 可选 customerID），返回流失概率、是否流失、风险等级、主要风险因素（最多 5 条，带原因）
  - `POST /predict/batch`：批量预测（上传 CSV，需含 19 个特征列，可含 customerID，单次 ≤ 5000 行），返回汇总 + 每条结果
- 判定规则与 10 一致：阈值 0.35（`predicted_churn`），风险等级 ≥0.60 高风险、0.35–0.60 中风险、<0.35 低风险。
- 已验证：上传 `data/test.csv`（1409 行）→ 高 449 / 中 290 / 低 670，与 10 表 27 一致；概率与 `results/pred_random_forest.csv` 的 `y_proba` 最大差 5e-5（四位小数舍入）。
- 说明：`/docs` 是 FastAPI 自动生成的接口调试页（Swagger），不是项目前端；可视化前端见下一节 `web\`。`python serve/main.py` 也可直接启动（与 uvicorn 命令等价）。

## 七、前端（P4 已完成，并已接真实后端 P3-6）

前端已从“演示版”切换为真实后端：登录调用 SpringBoot `/api/auth/login` 获取 JWT，之后所有请求自动带 `Authorization: Bearer <token>`；看板、风险名单、流失预测、模型信息的数据全部来自业务后端（MySQL）与模型服务。

启动顺序（三个都要开，预测依赖 P2）：

```bash
# 终端 1：模型服务（8000，单条/批量预测需要）
cd C:\xm1
C:/python313/python.exe serve/main.py

# 终端 2：业务后端（8080）
cd C:\xm1\src
.\mvnw spring-boot:run        # Git Bash 里用 ./mvnw spring-boot:run

# 终端 3：前端开发服务器（5173，/api 代理到 8080）
cd C:\xm1\web
npm install                   # 首次
npm run dev
```

> 也可以在 VSCode 按 `Ctrl+Shift+P` → `运行任务`，依次选 `启动-模型服务(8000)`、`启动-业务后端(8080)`、`启动-前端(5173)`。
>
> **最省事的方式**：双击 `C:\xm1\一键启动.bat`，会弹出 3 个黑窗口分别启动三个服务，等全部就绪后自动打开浏览器；演示完双击 `C:\xm1\一键停止.bat` 停止（再手动关掉 3 个黑窗口即可）。
>
> **让别人访问**：前端以 `--host 0.0.0.0` 启动，同一 WiFi/热点下的设备打开 `http://<本机局域网IP>:5173`（脚本启动完成时会打印 IPv4 地址，取 10.x / 192.168.x 那条）；`localhost` 只对本机有效。8000/8080 仍只监听本机，由 Vite 在服务端代理。若校园网禁止设备互通，改用手机热点。

- 浏览器打开：http://127.0.0.1:5173 ，账号 **admin** / 密码 **123456**（真实 JWT 登录，12 小时有效，token 存 localStorage，退出登录清除）
- 页面：
  - **登录页**：`POST /api/auth/login`，成功保存 token 与用户信息（右上角显示“系统管理员”）
  - **首页看板**：`GET /api/dashboard/overview` → 客户总数 / 高风险 / 随机森林 AUC / 推荐阈值 4 个指标卡 + 风险等级分布、三模型对比、特征重要性 Top10、阈值–代价曲线
  - **风险名单**：`GET /api/predictions/latest`（每个客户最新一条预测，共 1409 条，按概率倒序）+ `GET /api/dashboard/summary` 汇总卡；服务端分页、风险等级筛选、客户编号搜索、详情弹窗、导出当前页
  - **流失预测**：单条——搜索选择库中客户（或“加载高风险示例 0295-PPHDO”）→ `POST /api/predict/single` → 概率环形图 + 等级 + 风险因素；批量——`POST /api/predict/batch` 对全部 1409 位客户预测（约 1 秒）→ 汇总 + 前 15 条
  - **模型信息**：`GET /api/dashboard/overview` → 指标卡、特征重要性、防泄漏对照（表 30）、学习曲线（图 8）
- 技术栈：Vue 3 + Vue Router + Element Plus + ECharts + axios；`vite.config.js` 把 `/api` 代理到 `127.0.0.1:8080`（默认值，可用环境变量 `VITE_API_TARGET` 覆盖）。

## 八、业务后端（P3，已完成）

> 工程化部分的详细操作、验证与复盘写在 `docs\实验记录2.md`，本文件只放启动命令与接口清单。
> 端口约定：**5173 前端、8000 模型服务（FastAPI）、8080 业务后端（SpringBoot）**。

### 8.1 数据库初始化（P3-1，已完成）

- MySQL 8.0.41，库 `churn_db`（utf8mb4），本地演示账号 `root / root`
- 4 张表：`sys_user`（登录用户，1 条 admin/123456 存 BCrypt 密文）、`customer`（1409 条，来自 `data/test.csv`）、`prediction_record`（预测记录，P3-4 起写入）、`model_metric`（三模型指标 3 条）

```bash
cd C:\xm1
mysql -uroot -p < sql\01_schema.sql          # 建库建表
mysql -uroot -p < sql\02_seed_user.sql       # admin 账号
mysql -uroot -p < sql\03_seed_customer.sql   # 1409 条客户
mysql -uroot -p < sql\04_seed_metrics.sql    # 三模型指标
```

### 8.2 工程骨架与启动（P3-2，已完成）

- 技术栈：SpringBoot 3.5.16 + MyBatis-Plus 3.5.19 + MySQL + jjwt 0.13.0 + spring-security-crypto（BCrypt），JDK 23；构建用工程自带 Maven Wrapper（`mvnw`），无需单独安装 Maven

```bash
cd C:\xm1\src
.\mvnw spring-boot:run
```

- 已验证：`GET http://127.0.0.1:8080/api/health` → `{"status":"ok","service":"churn-backend","database":"ok","customers":1409,...}`
- 配置在 `src\src\main\resources\application.yml`（数据源、P2 地址 `app.predict.base-url`、JWT 密钥与过期时间）；数据库密码与 JWT 密钥是本地演示值，上线用环境变量覆盖

### 8.3 登录认证（P3-3，已完成）

- 账号：`admin` / `123456`（库中为 BCrypt 密文）
- 接口：
  - `POST /api/auth/login`，请求体 `{"username":"admin","password":"123456"}`，返回 `{token, tokenType:"Bearer", expiresIn:43200, user:{id,username,nickname,role}}`
  - `GET /api/auth/me`，请求头带 `Authorization: Bearer <token>`，返回当前登录用户
- 拦截器：`/api/**` 除 `/api/auth/login`、`/api/health` 外都要带 token；未带 / 无效 / 过期统一返回 401 `{"code":401,"message":"..."}`；`OPTIONS` 预检放行

```bash
# 登录拿 token（Git Bash）
TOKEN=$(curl -s -X POST http://127.0.0.1:8080/api/auth/login -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}' | C:/python313/python.exe -c "import sys,json;print(json.load(sys.stdin)['token'])")
curl -s http://127.0.0.1:8080/api/auth/me -H "Authorization: Bearer $TOKEN"
# 不带 token 访问受保护接口 → 401
curl -s http://127.0.0.1:8080/api/auth/me
```

### 8.4 客户管理与预测接口（P3-4，已完成）

- 客户接口：`GET /api/customers?page=1&size=10&keyword=&contract=`（分页、customerID 模糊搜索、合同类型筛选）、`GET /api/customers/{customerID}`（详情）
- 预测接口（SpringBoot 调 P2 模型服务，结果写入 `prediction_record`，操作人取 JWT 用户名）：
  - `POST /api/predict/single`，请求体 `{"customerID":"0295-PPHDO"}` → 概率 0.9275、高风险、5 条风险因素，与 10 号 notebook 表 27 一致
  - `POST /api/predict/batch`，请求体 `{"customerIDs":[...]}`（不传或为空 = 全部 1409 个客户）→ 高 449 / 中 290 / 低 670，耗时约 0.9 秒
  - `GET /api/predictions?page=1&size=20&riskLevel=&customerID=` → 预测记录分页（含风险因素数组）
- 错误提示：P2 未启动时预测返回 503 `模型服务未启动或无法连接（http://127.0.0.1:8000），请先启动 P2 模型服务`；客户不存在返回 404

```bash
TOKEN=$(curl -s -X POST http://127.0.0.1:8080/api/auth/login -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}' | C:/python313/python.exe -c "import sys,json;print(json.load(sys.stdin)['token'])")
curl -s "http://127.0.0.1:8080/api/customers?page=1&size=2" -H "Authorization: Bearer $TOKEN"
curl -s -X POST http://127.0.0.1:8080/api/predict/single -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" -d '{"customerID":"0295-PPHDO"}'
# 批量预测需同时启动 P2（8000）与业务后端（8080）
curl -s -X POST http://127.0.0.1:8080/api/predict/batch -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" -d '{}'
```

### 8.5 看板统计接口（P3-5，已完成）

- `GET /api/dashboard/overview`：看板首页一次拿全，返回 `summary`、`dataset`、`thresholds`、`models`、`featureImportance`、`thresholdCurve`、`leakage`、`learningCurve`、`trend`，字段名与前端原 `insights.json` 完全一致
- `GET /api/dashboard/summary`：汇总数字——客户 1409、已预测 1409、风险分布 高 449 / 中 290 / 低 670、预测流失 739、平均概率 0.4083、最优模型随机森林（AUC 0.8421）
- `GET /api/dashboard/trend`：按天统计预测次数（当前仅 2026-12-22 一天 1413 条）
- 数据来源：风险分布/流失/趋势查 `prediction_record`（按**每个客户最新一次预测**去重，重复预测不重复计数）；三模型指标查 `model_metric`；特征重要性、阈值曲线、学习曲线、防泄漏对照来自 `src\src\main\resources\data\insights.json`

```bash
curl -s "http://127.0.0.1:8080/api/dashboard/summary" -H "Authorization: Bearer $TOKEN"
curl -s "http://127.0.0.1:8080/api/dashboard/overview" -H "Authorization: Bearer $TOKEN"
```

### 8.6 前端接后端（P3-6，已完成）

- 新增 `GET /api/predictions/latest`：风险名单——每个客户只取最新一条预测（去重）分页，按流失概率倒序，支持 `riskLevel` 精确筛选、`keyword` 对客户编号模糊搜索
- 前端 `web\` 全部切换为真实接口：`/api/auth/login`（JWT）、`/api/dashboard/overview`、`/api/predictions/latest`、`/api/customers`、`/api/predict/single`、`/api/predict/batch`
- 启动顺序：P2（8000）→ 业务后端（8080）→ 前端（5173），见第七节
- 联调结果：登录 → 看板 4 图 → 风险名单（首行 0295-PPHDO 92.8%、共 1409 条）→ 单条预测 92.8%/高风险 → 批量 1409 → 449/290/670 → 模型信息，控制台 0 报错

## 九、部署（P5，已完成）

已产出完整的 Docker Compose + Nginx + HTTPS 部署配置。**本机未安装 Docker Desktop**，因此 `docker compose up` 这一条命令没有在本机实际执行；容器里的每一步（jar 打包与启动、环境变量注入、前端构建、Nginx 托管/反代/gzip/缓存/SPA 回退、HTTPS、无头浏览器端到端）都已用等价方式在本机实测通过，见 9.4。

### 9.1 部署架构

```
浏览器 ──HTTP 80 / HTTPS 443──▶ web（Nginx 容器，唯一对外入口）
                                  ├── /         → /usr/share/nginx/html（Vue 构建产物 dist，SPA 回退 index.html）
                                  └── /api/**   → backend:8080（SpringBoot，Docker 内网）
                                                    ├── mysql:3306（MySQL 8.0，数据卷 mysql-data）
                                                    └── predict:8000（FastAPI 模型服务，Docker 内网）
```

| 容器 | 镜像 / 构建 | 端口 | 说明 |
|---|---|---|---|
| `mysql` | `mysql:8.0`（官方） | 仅内网 3306 | 首次启动且数据卷为空时，自动按文件名顺序执行挂载的 `sql/01~04`：建库建表 + 用户 / 1409 客户 / 3 模型指标 |
| `predict` | 根目录上下文 + `deploy/predict/Dockerfile`（python:3.13-slim） | 仅内网 8000 | 只拷 `serve/`、`models/`、`results/` 两个 CSV；`uvicorn serve.main:app --host 0.0.0.0 --port 8000` |
| `backend` | 根目录上下文 + `deploy/backend/Dockerfile`（Maven 构建 → `eclipse-temurin:17-jre`） | 仅内网 8080 | 数据源 / 模型服务地址 / JWT 密钥全部由环境变量注入；健康检查 `/api/health` |
| `web` | 根目录上下文 + `deploy/web/Dockerfile`（Node 22 构建 → `nginx:stable-alpine`） | 80（`WEB_PORT` 可改） | 托管 dist + 反代 `/api` + gzip + 静态资源长缓存 + 安全响应头 + `/healthz` |

三个业务容器都带 `healthcheck`，启动顺序由 `depends_on: condition: service_healthy` 保证：mysql、predict 健康后才起 backend，backend 健康后才起 web。

### 9.2 一键部署（Docker）

前置：安装 Docker Desktop（Windows 需开启 WSL2）。在 `C:\xm1` 下：

```bash
docker compose up -d --build      # 首次拉基础镜像并构建 3 个业务镜像，需几分钟
docker compose ps                 # 四个容器应为 healthy（web 显示 running + healthy）
```

浏览器打开 **http://localhost** ，账号 **admin** / 密码 **123456**。

| 命令 | 作用 |
|---|---|
| `docker compose logs -f backend` | 跟踪某个服务日志（把 backend 换成 web / predict / mysql） |
| `docker compose up -d --build` | 改代码后重新构建并滚动启动 |
| `docker compose down` | 停止并删除容器（**保留** `mysql-data` 数据卷，数据不丢） |
| `docker compose down -v` | 停止并删除容器 + 数据卷；下次 `up` 会重新执行 `sql/` 初始化（恢复出厂数据） |

- **数据初始化只做一次**：`sql/` 只在 `mysql-data` 卷为空时执行；之后重启不会覆盖你在页面里新产生的预测记录。
- **配置项**（`.env.example` → 复制为 `.env` 即可覆盖，默认值已能直接运行）：

  | 变量 | 默认值 | 说明 |
  |---|---|---|
  | `MYSQL_ROOT_PASSWORD` | `root` | MySQL root 密码（仅容器内网用）；数据卷已存在时再改不生效，需 `down -v` |
  | `JWT_SECRET` | 演示串 | JWT HS512 签名密钥，至少 64 个字符；上线务必换随机串 |
  | `WEB_PORT` | `80` | HTTP 版对外端口；80 被占用时改成如 8088，访问 `http://localhost:8088` |
  | `HTTP_PORT` / `HTTPS_PORT` | `80` / `443` | 仅 `docker-compose.https.yml` 使用 |

- **端口不冲突**：只有 web 映射宿主机端口，MySQL / 后端 / 模型服务都不暴露到宿主机，开发机上的 3306 / 8080 / 8000 被本机服务占用也不影响容器部署。
- **开发 / 部署互不影响**：开发时（第七节）是本机三进程 + Vite 5173；部署后只访问 Nginx 的 80/443，`/api` 由 Nginx 反代到容器内后端。

### 9.3 HTTPS 部署

1. 把证书放到 `deploy/nginx/certs/`：`fullchain.pem`（证书链）、`privkey.pem`（私钥），获取方式见该目录 `README.md`（云厂商免费证书 / certbot / 本地 openssl 自签）。
2. 把 `deploy/nginx/https.conf` 里的 `server_name churn.example.com` 改成你的域名。
3. 执行：

```bash
docker compose -f docker-compose.https.yml up -d --build
```

- 效果：80 端口只做 `301 → https`；443 启用 TLSv1.2/1.3、HTTP/2、HSTS；SPA 回退、`/api` 反代、gzip、缓存规则与 HTTP 版一致。
- 两个 compose 文件的项目名同为 `churn-platform`、共用 `mysql-data` 卷，从 HTTP 版切到 HTTPS 版不会丢数据。
- 自签名证书浏览器会提示"不安全"，点"继续访问"即可，仅用于本地验证 HTTPS 配置。

### 9.4 验证记录（本机等价链路，2026-12-22 实测）

| 验证项 | 方式 | 结果 |
|---|---|---|
| 后端镜像构建步骤 | `src/pom.xml` 的 `java.version` 23 → **17**（对齐 `maven:3.9-eclipse-temurin-17` 与 `eclipse-temurin:17-jre`，本机 JDK 23 以 `--release 17` 编译通过），`./mvnw -q -DskipTests package` | 生成 `target/churn-backend-1.0.0.jar`（约 31 MB） |
| 后端环境变量注入 | `java -jar` 启动 8082，用 `SPRING_DATASOURCE_URL / USERNAME / PASSWORD`、`APP_PREDICT_BASE_URL`、`APP_JWT_SECRET` 覆盖 `application.yml` | `/api/health` → `{"status":"ok","database":"ok","customers":1409}` |
| 前端镜像构建步骤 | `npm run build` | 生成 `web/dist`，assets 全部带内容 hash |
| Nginx HTTP 站点 | 下载 nginx 1.30.9 for Windows，用 `deploy/nginx/default.conf` 仅替换 upstream（→127.0.0.1:8082）、root（→`web/dist`）、端口（→8088）后运行 | 首页 200；`/dashboard` `/risk` `/predict` `/model` `/login` 均 200（SPA 回退）；不存在的 assets 404；首页 `Cache-Control: no-cache`；assets `max-age=2592000` + gzip（`index-*.js` 1.2 MB → 392 KB）；`X-Content-Type-Options / X-Frame-Options / Referrer-Policy` 齐全；`/healthz` 200 |
| Nginx → 后端 → 模型服务 | 经 8088 全链路：未登录访问 → 401；登录 → 200（token 243 字符）；`overview` → 1409 / 449 / 0.4083；`predictions/latest` 首条 0295-PPHDO 0.9275 高风险；`predict/single` 0.11 s 返回 0.9275 + 5 条因素；`predict/batch` 全量 1409 条 0.95 s、响应 595 KB、高/中/低 449/290/670 | 全部 200；测试写入的 1 条单条 + 1409 条批量记录已删除，`prediction_record` 恢复 1413 行 / 1409 客户 |
| HTTPS 站点 | openssl 自签证书 + `deploy/nginx/https.conf`（仅改端口/证书路径/upstream）；`nginx -t` 通过后运行 8089/8443 | 80 → `301 https://…`；443 首页 200、`Strict-Transport-Security` 等头齐全；`/risk` SPA 回退 200；经 HTTPS 登录 / overview 正常（1409 / 449 / 0.4083）；assets gzip + 长缓存正常 |
| 生产构建端到端（无头 Edge 1440×950） | 8088 托管 `web/dist` + 环境变量启动的 jar（8082）+ P2（8000） | 未登录访问 `/dashboard` 跳 `/login`；点登录 → `/dashboard` 4 个 canvas、含 7,043 / 449 / 0.8421；风险名单首行 0295-PPHDO 92.8%、共 1409 条；流失预测页正常加载示例客户；直接刷新 `/model`（SPA 回退 + 登录态保持）3 个 canvas、含 0.7509 / 0.6294 / 0.8421；浏览器控制台日志 0 条 |
| compose 文件 | PyYAML 解析两个 compose 文件 | 4 个服务、卷、healthcheck 结构正确；`$$MYSQL_ROOT_PASSWORD` 转义正确 |
| 本地生产预览（无 Docker 备用） | `deploy/nginx/local-windows.conf` + `.tools/nginx-dl/nginx-1.30.9` 监听 8088，反代本机 8080 | 首页 / SPA 回退 / `api/health` / 登录均 200；assets gzip + 长缓存正常 |

> 未实际执行的部分：`docker compose up -d --build`（本机无 Docker）。安装 Docker Desktop 后如遇镜像拉取慢，可给 Docker 配置国内镜像加速器。

### 9.5 无 Docker 时的本地生产预览（可选）

本机暂时不装 Docker 时，可以用它演示"打包后的生产形态"（Nginx 直接托管 `web/dist`，不再依赖 Vite 开发服务器）：

```bash
# 前置：cd C:\xm1\web && npm run build（已构建过可跳过）；模型服务 8000、业务后端 8080 已启动（见第七节）
cd C:\xm1
.tools/nginx-dl/nginx-1.30.9/nginx.exe -p "C:/xm1/.tools/nginx-dl/nginx-1.30.9" -c "C:/xm1/deploy/nginx/local-windows.conf"
```

- 浏览器打开 **http://localhost:8088** （注意端口是 8088，不是 5173）。
- 停止：同一条命令末尾加 ` -s quit`。
- 该配置与容器里的站点规则一致，只把 upstream 从 `backend:8080` 换成本机 `127.0.0.1:8080`、端口换成 8088；`root` 与 `mime.types` 写的是本机 `C:/xm1` 路径，所以仅本机可用。
- `.tools/nginx-dl/` 是验证 P5 时下载的 nginx 1.30.9 for Windows，仅本机使用，打包不需要。

### 9.6 P5 新增 / 修改文件清单

| 文件 | 说明 |
|---|---|
| `docker-compose.yml` | HTTP 一键部署：mysql / predict / backend / web 四服务 + 健康检查 + 依赖顺序 + `mysql-data` 卷 |
| `docker-compose.https.yml` | HTTPS 版：多映射 443、挂载 `https.conf` 与证书目录 |
| `.env.example` | 环境变量模板（MySQL 密码、JWT 密钥、端口） |
| `.dockerignore` | 构建上下文排除：`web/node_modules`、`web/dist`、`src/target`、`data`、`docs`、`notebooks`、`.tools`、证书私钥等 |
| `deploy/predict/Dockerfile` | python:3.13-slim + `requirements.txt` + `serve/` + `models/` + 两个 results CSV |
| `deploy/backend/Dockerfile` | 多阶段：`maven:3.9-eclipse-temurin-17` 打包 → `eclipse-temurin:17-jre` + curl（健康检查） |
| `deploy/web/Dockerfile` | 多阶段：`node:22-alpine` 构建 → `nginx:stable-alpine` 托管 dist |
| `deploy/nginx/default.conf` | HTTP 站点：SPA 回退、`/api` 动态解析反代（Docker DNS）、gzip、缓存、安全头、`/healthz` |
| `deploy/nginx/https.conf` | HTTPS 站点：80 跳 443、TLSv1.2/1.3、HTTP/2、HSTS |
| `deploy/nginx/local-windows.conf` | 本机无 Docker 的本地生产预览（8088 → 本机 8080） |
| `deploy/nginx/certs/README.md` | 证书放置说明与三种获取方式（含 openssl 自签命令） |
| `src/pom.xml`（改） | `java.version` 23 → 17，匹配 LTS 构建/运行镜像 |
| `src/src/main/resources/application.yml`（改） | 数据源、模型服务地址、JWT 密钥改为 `${ENV:本地默认值}` 占位符，本地开发行为不变，容器内由环境变量注入 |
| `serve/requirements.txt`（改） | 依赖由 `>=` 改为 `==` 固定版本（与本地训练 / 保存模型环境一致，避免镜像里反序列化 joblib 模型出现版本警告或异常）；首段 `"""` 文档串改为 `#` 注释（pip 不认三引号） |
