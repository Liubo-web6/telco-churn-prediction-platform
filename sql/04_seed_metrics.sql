-- P3-1 种子数据：三模型测试集指标（来源 results/metrics_*.csv）
-- 执行：mysql -uroot -p < sql/04_seed_metrics.sql
USE churn_db;
DELETE FROM model_metric;
INSERT INTO model_metric
  (model_key, model_name, accuracy, precision_score, recall_score, f1, roc_auc, pr_auc,
   cv_roc_auc_mean, cv_roc_auc_std, cv_f1_mean, is_best)
VALUES
  ('decision_tree','决策树',0.7537,0.5253,0.7487,0.6174,0.8369,0.6246,0.8323,0.0091,0.6167,0),('random_forest','随机森林',0.7509,0.5201,0.7968,0.6294,0.8421,0.6519,0.8481,0.0096,0.6336,1),('svm_rbf','SVM-RBF',0.7956,0.6150,0.6150,0.6150,0.8338,0.6304,0.8424,0.0101,0.6041,0);
