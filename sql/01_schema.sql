-- P3-1 数据库初始化：建库 + 4 张表
-- 执行：mysql -uroot -p < sql/01_schema.sql
CREATE DATABASE IF NOT EXISTS churn_db
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE churn_db;

DROP TABLE IF EXISTS prediction_record;
DROP TABLE IF EXISTS customer;
DROP TABLE IF EXISTS sys_user;
DROP TABLE IF EXISTS model_metric;

-- 1. 系统用户（登录用）
CREATE TABLE sys_user (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  username VARCHAR(50) NOT NULL COMMENT '登录账号',
  password VARCHAR(100) NOT NULL COMMENT 'BCrypt 密文',
  nickname VARCHAR(50) NOT NULL DEFAULT '' COMMENT '显示名',
  role VARCHAR(20) NOT NULL DEFAULT 'ADMIN' COMMENT '角色',
  enabled TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  last_login_at DATETIME DEFAULT NULL COMMENT '最近登录时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户';

-- 2. 客户信息（来自 data/test.csv 的 1409 条，字段名与训练数据完全一致）
CREATE TABLE customer (
  customerID VARCHAR(20) NOT NULL COMMENT '客户编号',
  gender VARCHAR(10) NOT NULL COMMENT '性别',
  SeniorCitizen TINYINT NOT NULL DEFAULT 0 COMMENT '是否老年人 0否 1是',
  Partner VARCHAR(5) NOT NULL COMMENT '是否有伴侣',
  Dependents VARCHAR(5) NOT NULL COMMENT '是否有家属',
  tenure INT NOT NULL COMMENT '在网月数',
  PhoneService VARCHAR(5) NOT NULL COMMENT '电话服务',
  MultipleLines VARCHAR(25) NOT NULL COMMENT '多线路',
  InternetService VARCHAR(20) NOT NULL COMMENT '网络服务',
  OnlineSecurity VARCHAR(20) NOT NULL COMMENT '在线安全',
  OnlineBackup VARCHAR(20) NOT NULL COMMENT '在线备份',
  DeviceProtection VARCHAR(20) NOT NULL COMMENT '设备保护',
  TechSupport VARCHAR(20) NOT NULL COMMENT '技术支持',
  StreamingTV VARCHAR(20) NOT NULL COMMENT '电视流媒体',
  StreamingMovies VARCHAR(20) NOT NULL COMMENT '电影流媒体',
  Contract VARCHAR(20) NOT NULL COMMENT '合同类型',
  PaperlessBilling VARCHAR(5) NOT NULL COMMENT '无纸化账单',
  PaymentMethod VARCHAR(30) NOT NULL COMMENT '支付方式',
  MonthlyCharges DECIMAL(8,2) NOT NULL COMMENT '月消费',
  TotalCharges DECIMAL(10,2) NOT NULL COMMENT '累计消费',
  actual_churn TINYINT DEFAULT NULL COMMENT '真实标签 1流失 0留存（仅复盘评估用，不参与预测）',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '导入时间',
  PRIMARY KEY (customerID),
  KEY idx_contract (Contract),
  KEY idx_actual_churn (actual_churn)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户信息表（1409 条）';

-- 3. 预测记录（每次单条 / 批量预测落库一条）
CREATE TABLE prediction_record (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  batch_id VARCHAR(36) DEFAULT NULL COMMENT '批量任务号，单条预测为空',
  customerID VARCHAR(20) NOT NULL COMMENT '客户编号',
  churn_probability DECIMAL(6,4) NOT NULL COMMENT '流失概率 0-1',
  predicted_churn TINYINT NOT NULL COMMENT '是否预测流失 1是 0否',
  risk_level VARCHAR(10) NOT NULL COMMENT '高风险 / 中风险 / 低风险',
  risk_factors JSON DEFAULT NULL COMMENT '主要风险因素列表（JSON 数组）',
  threshold DECIMAL(4,2) NOT NULL DEFAULT 0.35 COMMENT '判定阈值',
  model VARCHAR(30) NOT NULL DEFAULT 'random_forest' COMMENT '模型标识',
  predict_type VARCHAR(10) NOT NULL DEFAULT 'single' COMMENT 'single 单条 / batch 批量',
  created_by VARCHAR(50) DEFAULT NULL COMMENT '操作人账号',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '预测时间',
  PRIMARY KEY (id),
  KEY idx_customer (customerID),
  KEY idx_batch (batch_id),
  KEY idx_risk (risk_level),
  KEY idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预测记录';

-- 4. 三模型测试集指标（看板「模型对比」用，来源 results/metrics_*.csv）
CREATE TABLE model_metric (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  model_key VARCHAR(30) NOT NULL COMMENT 'decision_tree / random_forest / svm_rbf',
  model_name VARCHAR(30) NOT NULL COMMENT '决策树 / 随机森林 / SVM-RBF',
  accuracy DECIMAL(6,4) NOT NULL COMMENT '准确率',
  precision_score DECIMAL(6,4) NOT NULL COMMENT '精确率',
  recall_score DECIMAL(6,4) NOT NULL COMMENT '召回率',
  f1 DECIMAL(6,4) NOT NULL COMMENT 'F1',
  roc_auc DECIMAL(6,4) NOT NULL COMMENT 'ROC-AUC',
  pr_auc DECIMAL(6,4) NOT NULL COMMENT 'PR-AUC',
  cv_roc_auc_mean DECIMAL(6,4) NOT NULL COMMENT 'CV ROC-AUC 均值',
  cv_roc_auc_std DECIMAL(6,4) NOT NULL COMMENT 'CV ROC-AUC 标准差',
  cv_f1_mean DECIMAL(6,4) NOT NULL COMMENT 'CV F1 均值',
  is_best TINYINT NOT NULL DEFAULT 0 COMMENT '1=最终上线模型',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_model_key (model_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='三模型测试集指标';
