# 数据说明

## 1. 来源与许可

| 项目 | 说明 |
|---|---|
| 数据集 | **Telco Customer Churn**（IBM Sample Data Sets） |
| 公开页面 | Kaggle：<https://www.kaggle.com/datasets/blastchar/telco-customer-churn>（原始文件名 `WA_Fn-UseC_-Telco-Customer-Churn.csv`） |
| 数据提供方 | IBM（Kaggle 页面由 `blastchar` 发布；IBM 社区另有新版） |
| 许可 | Kaggle 页面标注 **License: Data files © Original Authors**（数据文件版权归原作者） |
| 本项目用途 | 课程作品与学习展示，非商业用途；如需转载或再分发，请遵守原始页面条款并注明来源 |

> 本项目使用的 `Telco-Customer-Churn.csv` 是上述公开样例数据的副本：7,043 行 × 21 列，字段名与取值一致（本地仅重命名为 `Telco-Customer-Churn.csv`、换行统一为 LF，不改变数据内容）。

## 2. 文件清单

| 文件 | 数据行数（不含表头） | 大小 | 说明 |
|---|---:|---:|---|
| `Telco-Customer-Churn.csv` | 7,043 | 约 948 KB | 原始数据，目标列 `Churn` 为 `Yes` / `No`；`TotalCharges` 有 11 条空白串 |
| `telco_cleaned.csv` | 7,043 | 约 956 KB | 清洗后数据：`TotalCharges` 空白串按 `0.0` 填充（11 条均为 `tenure=0` 的新客），其余字段未改动；带 UTF-8 BOM（便于 Excel 直接打开） |
| `train.csv` | 5,634 | 约 758 KB | 分层 8:2 划分的训练集（`random_state=42`），`Churn` 编码为 `0/1`，流失率 26.54%（1,495 位流失客户） |
| `test.csv` | 1,409 | 约 190 KB | 分层 8:2 划分的测试集，只用于最终评估与系统演示的客户池（`customer` 表只导入这 1,409 条，含 374 位流失客户） |

前两个文件保留原始 21 列；`train.csv` / `test.csv` 保留 `customerID` 与 19 个入模特征及标签列 `Churn`。划分由 `notebooks/04_特征工程.ipynb` 生成，训练集不导入数据库，避免评估泄漏。

## 3. 字段说明（21 列）

| 字段 | 类型 | 含义 |
|---|---|---|
| `customerID` | 字符串 | 客户编号，格式为「4 位数字-5 位大写字母」的匿名编码，如 `7590-VHVEG` |
| `gender` | 类别 | 性别：`Female` / `Male` |
| `SeniorCitizen` | 0/1 | 是否为老年人（1 是，0 否） |
| `Partner` | 类别 | 是否有伴侣：`Yes` / `No` |
| `Dependents` | 类别 | 是否有受抚养人：`Yes` / `No` |
| `tenure` | 数值 | 在网时长（月） |
| `PhoneService` | 类别 | 是否开通电话服务 |
| `MultipleLines` | 类别 | 是否开通多条线路（含 `No phone service`） |
| `InternetService` | 类别 | 互联网服务类型：`DSL` / `Fiber optic` / `No` |
| `OnlineSecurity` | 类别 | 是否开通在线安全服务 |
| `OnlineBackup` | 类别 | 是否开通在线备份 |
| `DeviceProtection` | 类别 | 是否开通设备保护 |
| `TechSupport` | 类别 | 是否开通技术支持 |
| `StreamingTV` | 类别 | 是否开通流媒体电视 |
| `StreamingMovies` | 类别 | 是否开通流媒体电影 |
| `Contract` | 类别 | 合同类型：`Month-to-month` / `One year` / `Two year` |
| `PaperlessBilling` | 类别 | 是否使用无纸化账单 |
| `PaymentMethod` | 类别 | 支付方式（电子支票 / 邮寄支票 / 银行转账 / 信用卡自动扣款） |
| `MonthlyCharges` | 数值 | 月消费金额（美元） |
| `TotalCharges` | 数值 | 累计消费金额（美元）；原始文件为字符串，含 11 条空白串 |
| `Churn` | 标签 | 是否流失：原始为 `Yes` / `No`，建模时编码为 `1` / `0`（正样本率 26.54%） |

## 4. 隐私与合规

- 该数据集是 IBM 发布的**公开样例/合成数据**，不含姓名、身份证号、手机号、邮箱、详细住址、银行卡或支付账号等直接标识信息。
- `customerID` 是随机匿名编号，不对外暴露、也不能反推出任何真实个人；数据集本身来自公开渠道，不涉及真实运营商客户。
- 本项目**没有**使用任何个人隐私数据、课程内部数据或真实业务数据；仓库中也不包含数据库导出、`.env`、日志等本地运行产物（已在 `.gitignore` 中排除）。
- `sql/03_seed_customer.sql` 只包含 `test.csv` 的 1,409 条公开样例数据，供系统演示使用。

## 5. 复现方式

在仓库根目录执行 `pip install -r requirements.txt`，按 `notebooks/01` → `04` 顺序运行即可重新生成 `telco_cleaned.csv`、`train.csv`、`test.csv`（`random_state=42`，结果与仓库文件一致）。请勿手工修改 CSV；若更换数据源，请在 `notebooks/01_数据加载与概览.ipynb` 与 `02_数据质量核查.ipynb` 中同步更新核查口径。
